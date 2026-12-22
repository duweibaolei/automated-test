/**
 * 任务取消指令消费者
 * 按 executionId 把取消请求交给执行取消登记表，非法消息拒绝且不重新入队
 *
 * @Author ByDWL
 */

import {parseEnvelopeBody} from '../../messaging/consumer/consume-envelope.js'

/**
 * 创建任务取消消费者
 *
 * @param {object} params 依赖
 * @param {object} params.log 日志器
 * @param {object} params.cancellations 执行取消登记表
 * @returns {object} 消费者
 */
export function createCancelConsumer({log, cancellations}) {
    /**
     * 处理一条取消指令
     *
     * @param {object} envelope 消息信封
     */
    async function handle(envelope) {
        const message = parseEnvelopeBody(envelope, log, {
            label: '任务取消指令',
        })
        if (message === null) {
            return
        }

        const rawExecutionId = message?.executionId ?? null
        if (rawExecutionId === null || rawExecutionId === undefined || rawExecutionId === '') {
            log.warn('任务取消指令缺少 executionId, 消息被丢弃', {
                taskId: message?.taskId ?? null,
            })
            envelope.nack(false)
            return
        }
        // 雪花 ID 以字符串下发，统一按字符串比较；旧版本数值消息可能已丢精度，记录告警便于定位
        if (typeof rawExecutionId === 'number' && !Number.isSafeInteger(rawExecutionId)) {
            log.warn('任务取消指令的 executionId 为超出安全范围的数值，可能已丢失精度', {
                executionId: rawExecutionId,
                taskId: message?.taskId ?? null,
            })
        }
        const executionId = String(rawExecutionId)

        const matched = cancellations.requestCancel(executionId)
        log.info('收到任务取消指令', {
            executionId,
            taskId: message?.taskId ?? null,
            matched,
            reason: message?.reason ?? null,
        })
        envelope.ack()
    }

    return {handle}
}
