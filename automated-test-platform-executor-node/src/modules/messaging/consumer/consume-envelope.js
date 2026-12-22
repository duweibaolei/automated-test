/**
 * MQ 消费消息信封
 * 统一消息正文、投递信息以及 ACK/NACK 的异常处理
 *
 * @Author ByDWL
 */

import {BUFFER_ENCODING, TEXT_LIMIT} from '../../../constants/index.js'
import {toErrorText} from '../../../shared/error-message.js'

/**
 * 将 RabbitMQ 原始消息包装为消费信封
 *
 * 通道可能在处理过程中被关闭，因此确认动作失败不能抛出二次异常
 *
 * @param {object} params 依赖
 * @param {object} params.channel RabbitMQ 通道
 * @param {object} params.message RabbitMQ 原始消息
 * @param {object} params.log 日志器
 * @returns {object} 消费信封
 */
export function createConsumeEnvelope({channel, message, log}) {
    return {
        body: message.content.toString(BUFFER_ENCODING.UTF8),
        redelivered: message.fields.redelivered,
        deliveryTag: message.fields.deliveryTag,
        ack: () => {
            try {
                channel.ack(message)
            } catch (error) {
                log.warn('ACK 失败，通道已关闭', {reason: error.message})
            }
        },
        nack: (requeue) => {
            try {
                channel.nack(message, false, requeue)
            } catch (error) {
                log.warn('NACK 失败，通道已关闭', {reason: error.message})
            }
        },
    }
}

/**
 * 解析消息信封正文
 * JSON 解析失败时记录原因与预览、拒绝且不重入队，返回 null；
 * 解析成功后的必填字段校验仍由各消费者按自身契约处理。
 *
 * @param {object} envelope 消费信封
 * @param {object} log 日志器
 * @param {object} options 选项
 * @param {string} options.label 中文消息名，用于日志
 * @param {string} [options.level] 解析失败日志级别
 * @returns {unknown} 解析后的消息体，失败返回 null
 */
export function parseEnvelopeBody(envelope, log, {label, level = 'warn'}) {
    try {
        return JSON.parse(envelope.body)
    } catch (error) {
        log[level](`${label}解析失败，消息被丢弃`, {
            reason: toErrorText(error),
            preview: String(envelope.body).slice(0, TEXT_LIMIT.MESSAGE_PREVIEW),
        })
        envelope.nack(false)
        return null
    }
}
