/**
 * RabbitMQ 连接与消息编排
 * 负责连接、断线重连、发布确认、通用队列订阅及关闭，拓扑与待发消息交由独立模块维护
 *
 * @Author ByDWL
 */

import amqp from 'amqplib'

import {MIN_NODE_CONCURRENCY, RECONNECT_JITTER_RATIO} from '../../constants/index.js'
import {computeBackoffDelay} from '../../shared/backoff.js'
import {createConsumerRegistry} from './consumer/consumer-registry.js'
import {createPublisher} from './publisher.js'
import {assertTopology} from './topology.js'

/**
 * 创建 RabbitMQ 客户端
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @returns {object} 消息客户端
 */
export function createBroker({config, log, amqpClient = amqp}) {
    let connection = null
    let consumeChannel = null
    let publishChannel = null
    let reconnecting = false
    let stopping = false
    let reconnectTimer = null
    let reconnectAttempt = 0

    const publisher = createPublisher({config, log})
    const consumers = createConsumerRegistry({log})

    /**
     * 清理连接引用与发布器、消费者通道绑定
     */
    function resetState() {
        connection = null
        consumeChannel = null
        publishChannel = null
        publisher.detach()
        consumers.detach()
    }

    /**
     * 重置连接与消费者状态，必要时关闭已建立的连接
     * 连接中途失败时旧 TCP 连接不会自动释放，必须在重连前主动关闭
     *
     * @returns {Promise<void>} 完成信号
     */
    async function resetConnection() {
        const current = connection
        resetState()
        if (!current) {
            return
        }
        try {
            await current.close()
        } catch (error) {
            log.warn('关闭失败连接异常，已忽略', {reason: error.message})
        }
    }

    /**
     * 开启连接并恢复消费与待发消息
     *
     * @returns {Promise<void>} 完成信号
     */
    async function connect() {
        if (stopping) {
            return
        }
        try {
            connection = await amqpClient.connect(config.rabbitMq.url)
            connection.on('error', (error) => {
                log.error('RabbitMQ 连接异常', {reason: error.message})
            })
            connection.on('close', () => {
                resetState()
                if (!stopping) {
                    scheduleReconnect()
                }
            })

            consumeChannel = await connection.createChannel()
            publishChannel = await connection.createConfirmChannel()
            publisher.attach(publishChannel)
            const prefetch = Math.max(
                MIN_NODE_CONCURRENCY,
                config.rabbitMq.prefetch ?? config.node.concurrency,
            )
            await consumeChannel.prefetch(prefetch)
            await assertTopology(consumeChannel, config)
            log.info('RabbitMQ 已连接', {
                exchange: config.rabbitMq.exchange,
                commandQueue: config.rabbitMq.commandQueue,
                commandRoutingKey: config.rabbitMq.commandRoutingKey,
                resultRoutingKey: config.rabbitMq.resultRoutingKey,
                debugExchange: config.debug?.exchange ?? null,
                debugExecutionQueue: config.debug?.executionQueue ?? null,
                debugControlQueue: config.debug?.controlQueue ?? null,
                prefetch,
            })

            // 先补发待发结果再恢复消费：重投指令到达时结果已确认发布，任务消费者可安全跳过重复执行
            await publisher.flush()
            await consumers.attach(consumeChannel)
            // 连接与补发均成功后才重置退避计数
            reconnectAttempt = 0
        } catch (error) {
            log.error('RabbitMQ 连接失败，稍后重试', {reason: error.message})
            // 创建通道或声明拓扑失败时释放已建立的连接，避免连接与描述符累积
            await resetConnection()
            scheduleReconnect()
        }
    }

    /**
     * 安排断线重连
     * 连续失败按指数退避并叠加抖动，成功连接后归零，避免 Broker 长时间不可用时形成重连风暴
     */
    function scheduleReconnect() {
        if (stopping || reconnecting) {
            return
        }
        reconnecting = true
        const delay = computeBackoffDelay({
            attempt: reconnectAttempt,
            baseMs: config.rabbitMq.reconnectDelayMs,
            maxMs: config.rabbitMq.reconnectMaxDelayMs,
            jitterRatio: RECONNECT_JITTER_RATIO,
        })
        reconnectAttempt += 1
        reconnectTimer = setTimeout(async () => {
            reconnecting = false
            log.info('RabbitMQ 重连中', {attempt: reconnectAttempt, delay})
            await connect()
        }, delay)
    }

    /**
     * 登记队列订阅，连接就绪时立即开始消费，断线重连后自动恢复
     *
     * @param {object} spec 订阅描述
     * @param {string} spec.queue 队列名
     * @param {string} spec.label 中文消费名称，用于日志
     * @param {Function} spec.handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function subscribe(spec) {
        await consumers.subscribe(spec)
    }

    /**
     * 注销队列订阅并停止对应消费
     *
     * @param {string} queue 队列名
     * @returns {Promise<void>} 完成信号
     */
    async function unsubscribe(queue) {
        await consumers.unsubscribe(queue)
    }

    /**
     * 停止消费，不再接收新指令
     *
     * @returns {Promise<void>} 完成信号
     */
    async function stopConsume() {
        await consumers.stopAll()
    }

    /**
     * 关闭连接，关闭前尽力补发待发消息
     *
     * @returns {Promise<void>} 完成信号
     */
    async function close() {
        stopping = true
        if (reconnectTimer) {
            clearTimeout(reconnectTimer)
            reconnectTimer = null
        }
        try {
            if (publishChannel) {
                await publisher.flush()
            }
        } catch (error) {
            log.warn('关闭前补发待发消息失败', {
                pending: publisher.pending,
                reason: error.message,
            })
        }
        try {
            if (consumeChannel) {
                await consumeChannel.close()
            }
        } catch {
            // 关闭阶段的通道异常可直接忽略
        }
        try {
            if (publishChannel) {
                await publishChannel.close()
            }
        } catch {
            // 关闭阶段的通道异常可直接忽略
        }
        try {
            if (connection) {
                await connection.close()
            }
            log.info('RabbitMQ 连接已关闭')
        } catch {
            // 关闭阶段的连接异常可直接忽略
        }
    }

    return {
        connect,
        subscribe,
        unsubscribe,
        stopConsume,
        publish: publisher.publish,
        publishTransient: publisher.publishTransient,
        close,
        get pendingOutbox() {
            return publisher.pending
        },
    }
}
