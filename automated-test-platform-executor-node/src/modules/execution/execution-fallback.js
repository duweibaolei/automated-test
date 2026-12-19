/**
 * 执行异常兜底消息
 * 消费者遇到未捕获异常时，普通执行回传 error 结果，调试执行仅回传 FAILED 事件
 *
 * @Author ByDWL
 */

import {DEBUG_EVENT, EXECUTION_ERROR_PREFIX, EXECUTION_STATUS, TEXT_LIMIT,} from '../../constants/index.js'
import {formatLocalDateTime} from '../../shared/date-time.js'
import {toErrorText} from '../../shared/error-message.js'
import {buildDebugEvent, buildResultMessage} from './result/result-builder.js'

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
export function buildExecutionFallback({message, startedAt, error, isDebug}) {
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
