/**
 * 执行结果归类构造
 * 统一把预检失败、超时、取消、执行异常与正常结束转换为协议结果消息
 *
 * @Author ByDWL
 */

import {EXECUTION_ERROR_PREFIX, EXECUTION_STATUS, TEXT_LIMIT,} from '../../../constants/index.js'
import {formatLocalDateTime} from '../../../shared/date-time.js'
import {toErrorReason} from '../../../shared/error-message.js'
import {maskSecrets} from '../context/variables/secret-masker.js'
import {buildCancelledResult, buildFailureResult, buildResultMessage,} from '../result/result-builder.js'

/**
 * 构造预检失败结果
 *
 * @param {Date} startedAt 开始时间
 * @param {number|null} executionId 执行记录 ID
 * @param {object} checked 预检结果
 * @returns {object} 结果消息
 */
export function buildPrecheckErrorResult(startedAt, executionId, checked) {
    return buildFailureResult({
        executionId,
        startedAt,
        errorMessage: `[${checked.errorCode}] ${checked.errorMessage}`,
    })
}

/**
 * 构造执行超时结果
 *
 * @param {object} params 参数
 * @param {number|null} params.executionId 执行记录 ID
 * @param {Date} params.startedAt 开始时间
 * @param {number} params.executionTimeoutMs 执行总时长上限
 * @param {object[]} params.steps 已执行步骤
 * @param {object} params.artifactUrls 产物地址
 * @returns {object} 结果消息
 */
export function buildTimeoutResult({
                                       executionId,
                                       startedAt,
                                       executionTimeoutMs,
                                       steps,
                                       artifactUrls,
                                   }) {
    return buildFailureResult({
        executionId,
        startedAt,
        errorMessage: `执行超时：超过 ${executionTimeoutMs} ms`,
        steps,
        ...artifactUrls,
    })
}

/**
 * 构造取消结果
 *
 * @param {object} params 参数
 * @param {number|null} params.executionId 执行记录 ID
 * @param {Date} params.startedAt 开始时间
 * @param {object[]} params.steps 已执行步骤
 * @param {object} params.artifactUrls 产物地址
 * @returns {object} 结果消息
 */
export function buildCancelledOutcome({
                                          executionId,
                                          startedAt,
                                          steps,
                                          artifactUrls,
                                      }) {
    return buildCancelledResult({
        executionId,
        startedAt,
        steps,
        ...artifactUrls,
    })
}

/**
 * 构造执行异常结果
 *
 * @param {object} params 参数
 * @param {number|null} params.executionId 执行记录 ID
 * @param {Date} params.startedAt 开始时间
 * @param {unknown} params.error 异常
 * @param {object[]} params.steps 已执行步骤
 * @param {object} params.artifactUrls 产物地址
 * @returns {object} 结果消息
 */
export function buildExecutionErrorResult({
                                              executionId,
                                              startedAt,
                                              error,
                                              steps,
                                              artifactUrls,
                                          }) {
    const reason = toErrorReason(error)
    return buildFailureResult({
        executionId,
        startedAt,
        failedStep:
            steps.find((item) => item.errorMessage)?.stepOrder ?? null,
        errorMessage: `${EXECUTION_ERROR_PREFIX}${reason}`.slice(
            0,
            TEXT_LIMIT.ERROR_MESSAGE,
        ),
        steps,
        ...artifactUrls,
    })
}

/**
 * 构造正常结束结果
 *
 * @param {object} params 参数
 * @param {number|null} params.executionId 执行记录 ID
 * @param {Date} params.startedAt 开始时间
 * @param {object[]} params.steps 已执行步骤
 * @param {object} params.artifactUrls 产物地址
 * @param {Map<string, unknown>} params.values 变量表
 * @param {Set<string>} params.secretKeys 敏感键集合
 * @returns {{status: string, durationMs: number, result: object}} 执行结论
 */
export function buildFinalOutcome({
                                      executionId,
                                      startedAt,
                                      steps,
                                      artifactUrls,
                                      values,
                                      secretKeys,
                                  }) {
    const failedSteps = steps.filter((item) => item.errorMessage)
    const firstFailed = failedSteps[0] ?? null
    const status =
        failedSteps.length === 0
            ? EXECUTION_STATUS.PASSED
            : EXECUTION_STATUS.FAILED
    const durationMs = Date.now() - startedAt.getTime()
    const result = buildResultMessage({
        executionId,
        status,
        startTime: formatLocalDateTime(startedAt),
        endTime: formatLocalDateTime(new Date()),
        durationMs,
        failedStep: firstFailed ? firstFailed.stepOrder : null,
        errorMessage: firstFailed
            ? `步骤 ${firstFailed.stepOrder} 失败：${maskSecrets(
                firstFailed.errorMessage,
                values,
                secretKeys,
            )}`
            : null,
        steps,
        ...artifactUrls,
    })
    return {status, durationMs, result}
}
