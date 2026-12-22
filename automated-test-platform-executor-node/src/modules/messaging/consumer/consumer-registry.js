/**
 * MQ 消费订阅登记表
 * 统一维护队列订阅、消费标签注册与注销，连接重建后按登记顺序恢复全部订阅
 *
 * @Author ByDWL
 */

import {createConsumeEnvelope} from './consume-envelope.js'

/**
 * 创建消费订阅登记表
 *
 * @param {object} params 依赖
 * @param {object} params.log 日志器
 * @returns {object} 订阅登记表
 */
export function createConsumerRegistry({log}) {
    /** @type {Map<string, {queue: string, label: string, handler: Function, consumerTag: string|null}>} */
    const subscriptions = new Map()
    /** @type {object|null} */
    let channel = null

    /**
     * 在通道上启动单个订阅的消费
     *
     * @param {object} subscription 订阅项
     * @returns {Promise<void>} 完成信号
     */
    async function startSubscription(subscription) {
        if (!channel || subscription.consumerTag) {
            return
        }
        const reply = await channel.consume(
            subscription.queue,
            (message) => {
                if (!message) {
                    return
                }
                const envelope = createConsumeEnvelope({
                    channel,
                    message,
                    log,
                })
                Promise.resolve(subscription.handler(envelope)).catch(
                    (error) => {
                        log.error('消息处理未捕获异常', {reason: error.message})
                        envelope.nack(false)
                    },
                )
            },
            {noAck: false},
        )
        subscription.consumerTag = reply.consumerTag
        log.info(`已开始消费${subscription.label}`, {
            queue: subscription.queue,
            consumerTag: subscription.consumerTag,
        })
    }

    /**
     * 登记一个队列订阅，通道就绪时立即启动消费
     *
     * @param {object} spec 订阅描述
     * @param {string} spec.queue 队列名
     * @param {string} spec.label 中文消费名称，用于日志
     * @param {Function} spec.handler 消息处理函数
     * @returns {Promise<void>} 完成信号
     */
    async function subscribe({queue, label, handler}) {
        subscriptions.set(queue, {queue, label, handler, consumerTag: null})
        if (!channel) {
            log.warn(`${label}消费将在连接就绪后启动`, {queue})
            return
        }
        await startSubscription(subscriptions.get(queue))
    }

    /**
     * 注销一个队列订阅并取消消费
     *
     * @param {string} queue 队列名
     * @returns {Promise<void>} 完成信号
     */
    async function unsubscribe(queue) {
        const subscription = subscriptions.get(queue)
        if (!subscription) {
            return
        }
        subscriptions.delete(queue)
        if (!channel || !subscription.consumerTag) {
            return
        }
        const tag = subscription.consumerTag
        subscription.consumerTag = null
        try {
            await channel.cancel(tag)
            log.info(`已停止消费${subscription.label}`, {queue})
        } catch (error) {
            log.warn('停止消费失败', {queue, reason: error.message})
        }
    }

    /**
     * 绑定消费通道并恢复全部已登记订阅
     *
     * @param {object} newChannel RabbitMQ 消费通道
     * @returns {Promise<void>} 完成信号
     */
    async function attach(newChannel) {
        channel = newChannel
        for (const subscription of subscriptions.values()) {
            await startSubscription(subscription)
        }
    }

    /**
     * 通道断开时清理消费标签，保留订阅登记以便重连后恢复
     */
    function detach() {
        channel = null
        for (const subscription of subscriptions.values()) {
            subscription.consumerTag = null
        }
    }

    /**
     * 注销全部订阅，用于停止接收新指令
     *
     * @returns {Promise<void>} 完成信号
     */
    async function stopAll() {
        const queues = [...subscriptions.keys()]
        for (const queue of queues) {
            await unsubscribe(queue)
        }
    }

    /**
     * 当前订阅队列列表
     *
     * @returns {string[]} 队列名列表
     */
    function list() {
        return [...subscriptions.keys()]
    }

    return {subscribe, unsubscribe, attach, detach, stopAll, list}
}
