/**
 * RabbitMQ 连接与消息编排
 * 负责连接、断线重连、发布确认、消费注册及关闭，拓扑与待发消息交由独立模块维护
 *
 * @Author ByDWL
 */

import amqp from 'amqplib'

import {MIN_NODE_CONCURRENCY, RECONNECT_JITTER_RATIO} from '../../constants/index.js'
import {computeBackoffDelay} from '../../shared/backoff.js'
import {createConsumeEnvelope} from './consume-envelope.js'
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
    let consumerHandler = null
    let consumerTag = null
    let debugExecutionHandler = null
    let debugExecutionConsumerTag = null
    let controlHandler = null
    let controlConsumerTag = null
    let cancelHandler = null
    let cancelConsumerTag = null
    let reconnecting = false
    let stopping = false
    let reconnectTimer = null
    let reconnectAttempt = 0

    const publisher = createPublisher({config, log})

    /**
     * 重置连接与消费者标签，必要时关闭已建立的连接
     * 连接中途失败时旧 TCP 连接不会自动释放，必须在重连前主动关闭
     *
     * @returns {Promise<void>} 完成信号
     */
    async function resetConnection() {
        const current = connection
        connection = null
        consumeChannel = null
        publishChannel = null
        publisher.detach()
        consumerTag = null
        debugExecutionConsumerTag = null
        controlConsumerTag = null
        cancelConsumerTag = null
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
                consumeChannel = null
                publishChannel = null
                publisher.detach()
                consumerTag = null
                debugExecutionConsumerTag = null
                controlConsumerTag = null
                cancelConsumerTag = null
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

            if (consumerHandler) {
                await startConsume(consumerHandler)
            }
            if (debugExecutionHandler) {
                await startDebugExecutionConsume(debugExecutionHandler)
            }
            if (controlHandler) {
                await startControlConsume(controlHandler)
            }
            if (cancelHandler) {
                await startCancelConsume(cancelHandler)
            }
            await publisher.flush()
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
     * 在指定队列上注册消费
     *
     * @param {object} channel RabbitMQ 通道
     * @param {string} queue 队列名
     * @param {Function} handler 消息处理函数
     * @returns {Promise<string>} 消费者标签
     */
    async function consumeQueue(channel, queue, handler) {
        const reply = await channel.consume(
            queue,
            (message) => {
                if (!message) {
                    return
                }
                const envelope = createConsumeEnvelope({
                    channel,
                    message,
                    log,
                })
                Promise.resolve(handler(envelope)).catch((error) => {
                    log.error('消息处理未捕获异常', {reason: error.message})
                    envelope.nack(false)
                })
            },
            {noAck: false},
        )
        return reply.consumerTag
    }

    /**
     * 启动共享指令队列消费
     *
     * @param {Function} handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function startConsume(handler) {
        const channel = consumeChannel
        if (!channel) {
            log.warn('通道未就绪，消费将在重连后启动')
            return
        }
        consumerTag = await consumeQueue(
            channel,
            config.rabbitMq.commandQueue,
            handler,
        )
        log.info('已开始消费执行指令', {
            queue: config.rabbitMq.commandQueue,
            consumerTag,
        })
    }

    /**
     * 启动节点专属调试执行队列消费
     * <p>
     * 复用任务处理器，与共享指令队列通过不同路由键隔离，避免同一条指令双投
     *
     * @param {Function} handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function startDebugExecutionConsume(handler) {
        const channel = consumeChannel
        if (!channel || !config.debug) {
            log.warn('通道未就绪，调试执行消费将在重连后启动')
            return
        }
        debugExecutionConsumerTag = await consumeQueue(
            channel,
            config.debug.executionQueue,
            handler,
        )
        log.info('已开始消费调试执行指令', {
            queue: config.debug.executionQueue,
            consumerTag: debugExecutionConsumerTag,
        })
    }

    /**
     * 启动调试控制队列消费
     *
     * @param {Function} handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function startControlConsume(handler) {
        const channel = consumeChannel
        if (!channel || !config.debug) {
            log.warn('通道未就绪，调试控制消费将在重连后启动')
            return
        }
        controlConsumerTag = await consumeQueue(
            channel,
            config.debug.controlQueue,
            handler,
        )
        log.info('已开始消费调试控制指令', {
            queue: config.debug.controlQueue,
            consumerTag: controlConsumerTag,
        })
    }

    /**
     * 启动任务取消队列消费
     *
     * @param {Function} handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function startCancelConsume(handler) {
        const channel = consumeChannel
        if (!channel || !config.cancel) {
            log.warn('通道未就绪，任务取消消费将在重连后启动')
            return
        }
        cancelConsumerTag = await consumeQueue(
            channel,
            config.cancel.queue,
            handler,
        )
        log.info('已开始消费任务取消指令', {
            queue: config.cancel.queue,
            consumerTag: cancelConsumerTag,
        })
    }

    /**
     * 注册共享指令消费处理器
     *
     * @param {Function} handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function consume(handler) {
        consumerHandler = handler
        await startConsume(handler)
    }

    /**
     * 注册调试执行消费处理器
     *
     * @param {Function} handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function consumeDebugExecution(handler) {
        debugExecutionHandler = handler
        await startDebugExecutionConsume(handler)
    }

    /**
     * 注册调试控制消费处理器
     *
     * @param {Function} handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function consumeDebugControl(handler) {
        controlHandler = handler
        await startControlConsume(handler)
    }

    /**
     * 注册任务取消消费处理器
     *
     * @param {Function} handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function consumeCancel(handler) {
        cancelHandler = handler
        await startCancelConsume(handler)
    }

    /**
     * 停止消费，不再接收新指令
     *
     * @returns {Promise<void>} 完成信号
     */
    async function stopConsume() {
        if (!consumeChannel) {
            return
        }
        const channel = consumeChannel
        const tags = [
            consumerTag,
            debugExecutionConsumerTag,
            controlConsumerTag,
            cancelConsumerTag,
        ].filter(Boolean)
        consumerTag = null
        debugExecutionConsumerTag = null
        controlConsumerTag = null
        cancelConsumerTag = null
        for (const tag of tags) {
            try {
                await channel.cancel(tag)
            } catch (error) {
                log.warn('停止消费失败', {reason: error.message})
            }
        }
        if (tags.length) {
            log.info('已停止消费执行指令、调试执行指令、调试控制指令与任务取消指令')
        }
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
        consume,
        consumeDebugExecution,
        consumeDebugControl,
        consumeCancel,
        stopConsume,
        publish: publisher.publish,
        publishTransient: publisher.publishTransient,
        close,
        get pendingOutbox() {
            return publisher.pending
        },
    }
}
