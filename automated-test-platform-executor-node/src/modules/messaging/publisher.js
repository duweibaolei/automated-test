/**
 * 消息发布与待发队列
 * 负责发布确认、瞬时消息与断线待发落盘；连接建立与消费注册由 broker 维护
 *
 * @Author ByDWL
 */

import {
    BUFFER_ENCODING,
    LOG_MESSAGE_TYPE,
    MESSAGE_CONTENT_ENCODING,
    MESSAGE_CONTENT_TYPE,
    RESULT_MESSAGE_TYPE,
} from '../../constants/index.js'
import {createOutbox} from './outbox.js'

/**
 * 标记发布失败错误：消息已进入待发队列，调用方不得回传兜底结果或重跑执行
 *
 * @param {unknown} error 原始发布错误
 * @returns {Error} 带 resultQueued 标记的错误
 */
function markResultQueued(error) {
    const queuedError =
        error instanceof Error ? error : new Error(String(error))
    queuedError.resultQueued = true
    return queuedError
}

/**
 * 创建消息发布器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @returns {object} 发布器
 */
export function createPublisher({config, log}) {
    let publishChannel = null

    const outbox = createOutbox({
        log,
        publish: doPublish,
        isReady: () => Boolean(publishChannel),
        filePath: config.rabbitMq.outbox?.filePath ?? null,
        maxEntries: config.rabbitMq.outbox?.maxEntries,
    })

    /**
     * 执行带发布确认的消息发布
     *
     * @param {string} routingKey 路由键
     * @param {object} payload 消息负载
     * @param {object} [options] 发布选项
     * @param {boolean} [options.persistent] 是否持久化
     * @param {string} [options.type] 消息类型
     * @returns {Promise<void>} 完成信号
     */
    async function doPublish(routingKey, payload, options = {}) {
        const {persistent = true, type = RESULT_MESSAGE_TYPE} = options
        const body = Buffer.from(JSON.stringify(payload), BUFFER_ENCODING.UTF8)
        // 单条消息确认：任一并发消息被 nack 只影响该条，不牵连同批已成功投递的消息
        await new Promise((resolve, reject) => {
            publishChannel.publish(
                config.rabbitMq.exchange,
                routingKey,
                body,
                {
                    persistent,
                    contentType: MESSAGE_CONTENT_TYPE,
                    contentEncoding: MESSAGE_CONTENT_ENCODING,
                    type,
                    timestamp: Math.floor(Date.now() / 1000),
                },
                (error) => {
                    if (error) {
                        reject(error)
                        return
                    }
                    resolve()
                },
            )
        })
    }

    /**
     * 发布瞬时消息，断线时直接失败且不进入待发队列
     * 执行日志与心跳只服务实时观察，离线旧消息没有补发价值
     *
     * @param {string} routingKey 路由键
     * @param {object} payload 消息负载
     * @returns {Promise<void>} 完成信号
     */
    async function publishTransient(routingKey, payload) {
        if (!publishChannel) {
            throw new Error('RabbitMQ 未连接')
        }
        await doPublish(routingKey, payload, {
            persistent: false,
            type: LOG_MESSAGE_TYPE,
        })
    }

    /**
     * 发布结果消息，断线或发布确认失败时先落盘待发再抛出
     * 调用方只有在落盘成功后才 ACK 指令，进程被强杀也能在重启后重放；
     * 抛出的错误带 resultQueued=true 标记，表示结果已交由待发队列，不得再生成兜底结果或重跑执行
     *
     * @param {string} routingKey 路由键
     * @param {object} payload 消息负载
     * @returns {Promise<void>} 完成信号
     */
    async function publish(routingKey, payload) {
        if (!publishChannel) {
            outbox.enqueue(routingKey, payload)
            throw markResultQueued(new Error('RabbitMQ 未连接'))
        }
        try {
            await doPublish(routingKey, payload)
        } catch (error) {
            outbox.enqueue(routingKey, payload)
            throw markResultQueued(error)
        }
    }

    /**
     * 补发待发消息
     *
     * @returns {Promise<void>} 完成信号
     */
    async function flush() {
        await outbox.flush()
    }

    return {
        /**
         * 绑定发布通道
         *
         * @param {object} channel 发布确认通道
         */
        attach(channel) {
            publishChannel = channel
        },
        /**
         * 解除发布通道
         */
        detach() {
            publishChannel = null
        },
        publish,
        publishTransient,
        flush,
        get pending() {
            return outbox.pending
        },
    }
}
