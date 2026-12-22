/**
 * 执行指令消息校验
 * 统一解析消息正文并校验 executionId，不可恢复消息拒绝且不重入队
 *
 * @Author ByDWL
 */

import {parseEnvelopeBody} from '../../messaging/consumer/consume-envelope.js'

/**
 * 解析并校验执行指令消息
 *
 * @param {object} envelope 消息信封
 * @param {object} log 日志器
 * @returns {object|null} 合法执行指令，非法返回 null
 */
export function parseTaskMessage(envelope, log) {
    // 无法解析时没有 executionId，无法回传可关联结果，只记录并丢弃
    const message = parseEnvelopeBody(envelope, log, {
        label: '执行指令',
        level: 'error',
    })
    if (message === null) {
        return null
    }

    if (
        !message ||
        typeof message !== 'object' ||
        message.executionId === null ||
        message.executionId === undefined
    ) {
        log.error('执行指令缺少 executionId, 无法回传结果，消息被丢弃', {
            taskId: message?.taskId ?? null,
        })
        envelope.nack(false)
        return null
    }
    return message
}
