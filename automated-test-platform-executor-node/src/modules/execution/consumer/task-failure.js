/**
 * 执行异常兜底回传
 * 消费者遇到未捕获异常时，普通执行回传 error 结果，调试执行仅回传 FAILED 事件
 *
 * @Author ByDWL
 */

import {DEBUG_EVENT, EXECUTION_ERROR_PREFIX, EXECUTION_STATUS, TEXT_LIMIT,} from '../../../constants/index.js'
import {formatLocalDateTime} from '../../../shared/date-time.js'
import {toErrorText} from '../../../shared/error-message.js'
import {buildDebugEvent, buildResultMessage} from '../result/result-builder.js'

/**
 * 构建执行异常兜底结果
 *
 * @param {object} params 参数
 * @param {object} params.message 指令消息
 * @param {Date} params.startedAt 开始时间
 * @param {unknown} params.error 异常
 * @param {boolean} params.isDebug 是否调试指令
 * @returns {object} 结果消息或调试事件
 */
function buildExecutionFallback({message, startedAt, error, isDebug}) {
    const reason = toErrorText(error)
    const errorMessage = `${EXECUTION_ERROR_PREFIX}${reason}`.slice(
        0,
        TEXT_LIMIT.ERROR_MESSAGE,
    )
    if (isDebug) {
        return buildDebugEvent({
            executionId: message.executionId,
            debugSessionId: message.debugSessionId,
            debugEvent: DEBUG_EVENT.FAILED,
            errorMessage,
        })
    }
    return buildResultMessage({
        executionId: message.executionId,
        status: EXECUTION_STATUS.ERROR,
        startTime: formatLocalDateTime(startedAt),
        endTime: formatLocalDateTime(new Date()),
        durationMs: Date.now() - startedAt.getTime(),
        failedStep: null,
        errorMessage,
        steps: [],
    })
}

/**
 * 创建执行异常兜底回传器
 *
 * @param {object} params 依赖
 * @param {object} params.log 日志器
 * @param {object} params.resultPublisher 结果发布器
 * @returns {object} 兜底回传器
 */
export function createTaskFailureReporter({log, resultPublisher}) {
    /**
     * 回传执行异常兜底结果
     *
     * @param {object} context 执行上下文
     * @param {object} context.message 指令消息
     * @param {Date} context.startedAt 开始时间
     * @param {boolean} context.isDebug 是否为调试执行
     * @param {unknown} context.error 执行异常
     * @returns {Promise<{delivered: boolean, queued: boolean}>} 投递结果与是否已进入待发队列
     */
    async function report({message, startedAt, isDebug, error}) {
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
            await resultPublisher.publish(fallback)
            return {delivered: true, queued: false}
        } catch (publishError) {
            log.error('兜底结果回传失败', {
                executionId: message.executionId,
                reason: toErrorText(publishError),
            })
            return {
                delivered: false,
                queued: publishError?.resultQueued === true,
            }
        }
    }

    return {report}
}
