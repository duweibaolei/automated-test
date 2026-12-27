/**
 * 任务执行指令消费者
 * 完成浏览器能力校验、executionId 幂等、并发控制、执行分发、结果回传和 ACK；
 * 结果与兜底结果均投递失败时拒绝并进入死信
 *
 * @Author ByDWL
 */

import {RESULT_PUBLISH_FAILED} from '../../../constants/index.js'
import {toErrorText} from '../../../shared/error-message.js'
import {isBrowserCompatible} from '../context/validation/browser-capability.js'
import {createTaskDispatcher} from './task-dispatcher.js'
import {createTaskFailureReporter} from './task-failure.js'
import {parseTaskMessage} from './task-message.js'

/**
 * 创建任务执行消费者
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object} params.resultPublisher 结果发布器
 * @param {object} params.runner 普通执行编排器
 * @param {object} params.debugRunner 调试执行器
 * @param {object} params.semaphore 并发信号量
 * @param {object} params.dedupe 执行指令幂等登记表
 * @returns {object} 消费者
 */
export function createTaskExecutionConsumer({
                                                config,
                                                log,
                                                resultPublisher,
                                                runner,
                                                debugRunner,
                                                semaphore,
                                                dedupe,
                                            }) {
    const dispatcher = createTaskDispatcher({runner, debugRunner, resultPublisher})
    const failureReporter = createTaskFailureReporter({log, resultPublisher})

    /**
     * 处理一条指令消息
     *
     * @param {object} envelope 消息信封
     */
    async function handle(envelope) {
        const message = parseTaskMessage(envelope, log)
        if (message === null) {
            return
        }

        // 浏览器能力不匹配时进入服务端死信队列，旧消息未声明类型则不限制
        if (!isBrowserCompatible(message.browserType, config.browser.type)) {
            log.warn('浏览器类型不匹配，拒绝执行并进入死信', {
                executionId: message.executionId,
                required: message.browserType,
                supported: config.browser.type,
            })
            envelope.nack(false)
            return
        }

        // 同一 executionId 只执行一次：已完成或本进程仍在执行时直接确认
        const decision = dedupe.begin(message.executionId, {
            redelivered: envelope.redelivered === true,
        })
        if (!decision.run) {
            log.warn('执行指令已受理，跳过执行', {
                executionId: message.executionId,
                taskId: message.taskId ?? null,
                skipReason: decision.reason,
            })
            envelope.ack()
            return
        }
        if (decision.retryReason) {
            log.warn('执行指令重跑', {
                executionId: message.executionId,
                taskId: message.taskId ?? null,
                runReason: decision.reason,
                retryReason: decision.retryReason,
            })
        }

        await semaphore.acquire()
        const startedAt = new Date()
        const isDebug =
            message.debugSessionId !== null &&
            message.debugSessionId !== undefined
        try {
            let failure = null
            try {
                await dispatcher.dispatch({message, isDebug})
            } catch (error) {
                failure = error
            }

            // 结果发布失败但已进入待发队列：不得回传兜底结果或重跑执行，等待重连补发结果
            if (failure?.resultQueued === true) {
                dedupe.markResultQueued(message.executionId)
                log.warn('执行结果已进入待发队列，等待重连补发，原指令暂不确认', {
                    executionId: message.executionId,
                    debugSessionId: message.debugSessionId ?? null,
                })
                envelope.nack(false)
                return
            }

            // 执行异常与未入队的结果投递失败先回传 error 兜底结果，兜底也失败才拒绝进死信
            if (failure) {
                const outcome = await failureReporter.report({
                    message,
                    startedAt,
                    isDebug,
                    error: failure,
                })
                if (!outcome.delivered) {
                    if (outcome.queued) {
                        dedupe.markResultQueued(message.executionId)
                        log.warn('兜底结果已进入待发队列，等待重连补发，原指令暂不确认', {
                            executionId: message.executionId,
                            debugSessionId: message.debugSessionId ?? null,
                        })
                        envelope.nack(false)
                        return
                    }
                    dedupe.markFailed(message.executionId, {
                        retryable: true,
                        reason: RESULT_PUBLISH_FAILED,
                    })
                    log.error('执行结果与兜底结果均投递失败，消息已拒绝并进入死信，需人工重放', {
                        executionId: message.executionId,
                        debugSessionId: message.debugSessionId ?? null,
                        reason: toErrorText(failure),
                    })
                    envelope.nack(false)
                    return
                }
            }

            dedupe.markDone(message.executionId)
            envelope.ack()
        } finally {
            semaphore.release()
        }
    }

    return {handle}
}
