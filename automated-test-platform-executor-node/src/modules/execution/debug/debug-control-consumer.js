/**
 * 调试控制指令消费者
 * 解析控制消息并按 sessionId 投递到当前调试闸门，非法消息拒绝且不重新入队
 *
 * @Author ByDWL
 */

import {parseEnvelopeBody} from '../../messaging/consumer/consume-envelope.js'
import {isDebugCommand} from './debug-gate.js'

/**
 * 创建调试控制消费者
 *
 * @param {object} params 依赖
 * @param {object} params.log 日志器
 * @param {object} params.debugGates 调试闸门注册表
 * @returns {object} 消费者
 */
export function createDebugControlConsumer({log, debugGates}) {
    /**
     * 处理一条控制指令
     *
     * @param {object} envelope 消息信封
     */
    async function handle(envelope) {
        const message = parseEnvelopeBody(envelope, log, {
            label: '调试控制指令',
        })
        if (message === null) {
            return
        }

        const sessionId = message?.sessionId ?? null
        const command = message?.command ?? null
        if (sessionId === null || !isDebugCommand(command)) {
            log.warn('调试控制指令无效，消息被丢弃', {sessionId, command})
            envelope.nack(false)
            return
        }

        const delivered = debugGates.deliver(sessionId, command)
        if (!delivered) {
            log.debug('未找到匹配的调试闸门，指令已忽略', {
                sessionId,
                command,
            })
        } else {
            log.info('调试控制指令已投递', {sessionId, command})
        }
        envelope.ack()
    }

    return {handle}
}
