/**
 * 任务执行指令消费者
 * 完成消息解析、浏览器能力校验、executionId 幂等、并发控制、执行、结果回传和 ACK；
 * 不可恢复消息拒绝且不重入队，结果与兜底结果均投递失败时拒绝并进入死信
 *
 * @Author ByDWL
 */

import {RESULT_PUBLISH_FAILED} from '../../constants/index.js'
import {toErrorText} from '../../shared/error-message.js'
import {parseEnvelopeBody} from '../messaging/consume-envelope.js'
import {isBrowserCompatible} from './browser-capability.js'
import {buildExecutionFallback} from './execution-fallback.js'
import {ResultPublishError} from './result-publish-error.js'

/**
 * 创建任务执行消费者
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object} params.broker RabbitMQ 客户端
 * @param {object} params.runner 普通执行编排器
 * @param {object} params.debugRunner 调试执行器
 * @param {object} params.semaphore 并发信号量
 * @param {object} params.dedupe 执行指令幂等登记表
 * @returns {object} 消费者
 */
export function createTaskExecutionConsumer({
                                                config,
                                                log,
                                                broker,
                                                runner,
                                                debugRunner,
                                                semaphore,
                                                dedupe,
                                            }) {
    /**
     * 处理一条指令消息
     *
     * @param {object} envelope 消息信封
     */
    async function handle(envelope) {
        // 无法解析时没有 executionId，无法回传可关联结果，只记录并丢弃
        const message = parseEnvelopeBody(envelope, log, {
            label: '执行指令',
            level: 'error',
        })
        if (message === null) {
            return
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
            let executionError = null
            let publishError = null
            try {
                if (isDebug) {
                    await debugRunner.run(message, async (event) => {
                        try {
                            await broker.publish(config.rabbitMq.resultRoutingKey, event)
                        } catch (error) {
                            throw new ResultPublishError(error)
                        }
                    })
                } else {
                    const {result} = await runner.run(message)
                    try {
                        await broker.publish(config.rabbitMq.resultRoutingKey, result)
                    } catch (error) {
                        throw new ResultPublishError(error)
                    }
                }
            } catch (error) {
                if (error instanceof ResultPublishError) {
                    publishError = error
                } else {
                    executionError = error
                }
            }

            // 执行异常与结果投递失败都先回传 error 兜底结果，兜底也失败才拒绝进死信
            const fallbackError = executionError ?? publishError
            if (fallbackError) {
                const delivered = await publishExecutionFailure({
                    message,
                    startedAt,
                    isDebug,
                    error: fallbackError,
                })
                if (!delivered) {
                    dedupe.markFailed(message.executionId, {
                        retryable: true,
                        reason: RESULT_PUBLISH_FAILED,
                    })
                    log.error('执行结果与兜底结果均投递失败，消息已拒绝并进入死信，需人工重放', {
                        executionId: message.executionId,
                        debugSessionId: message.debugSessionId ?? null,
                        reason: toErrorText(fallbackError),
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

    /**
     * 发布执行异常兜底结果
     *
     * @param {object} context 执行上下文
     * @param {object} context.message 指令消息
     * @param {Date} context.startedAt 开始时间
     * @param {boolean} context.isDebug 是否为调试执行
     * @param {unknown} context.error 执行异常
     * @returns {Promise<boolean>} 投递成功返回 true
     */
    async function publishExecutionFailure({message, startedAt, isDebug, error}) {
        log.error('执行处理异常，回传 error 结果', {
            executionId: message.executionId,
            debugSessionId: message.debugSessionId ?? null,
            reason: toErrorText(error),
        })
        const fallback = buildExecutionFallback({
            message,
            startedAt,
            error,
            isDebug,
        })
        try {
            await broker.publish(config.rabbitMq.resultRoutingKey, fallback)
            return true
        } catch (publishError) {
            log.error('兜底结果回传失败', {
                executionId: message.executionId,
                reason: toErrorText(publishError),
            })
            return false
        }
    }

    return {handle}
}
