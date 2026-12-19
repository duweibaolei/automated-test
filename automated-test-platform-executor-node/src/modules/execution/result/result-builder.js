/**
 * 执行结果构造
 * 输出字段与 Java ExecutionResultMessage 对齐，统一使用 camelCase
 *
 * @Author ByDWL
 */

import {EXECUTION_STATUS} from '../../../constants/index.js'
import {formatLocalDateTime} from '../../../shared/date-time.js'

export {formatLocalDateTime}

/**
 * 构造步骤结果
 *
 * @param {object} step 步骤结果字段
 * @returns {object} 步骤结果消息
 */
export function buildStepResult(step) {
    return {
        stepOrder: step.stepOrder ?? null,
        actionType: step.actionType ?? null,
        assertType: step.assertType ?? null,
        assertPassed: step.assertPassed ?? null,
        actualValue: step.actualValue ?? null,
        durationMs: step.durationMs ?? null,
        errorMessage: step.errorMessage ?? null,
        locatorUsed: step.locatorUsed ?? null,
    }
}

/**
 * 构造执行异常结果
 *
 * @param {object} params 结果参数
 * @param {number|null} params.executionId 执行记录 ID
 * @param {Date} params.startedAt 开始时间
 * @param {string} params.errorMessage 错误信息
 * @param {object[]} [params.steps] 已执行步骤
 * @param {number|null} [params.failedStep] 失败步骤
 * @param {string|null} [params.screenshotUrl] 截图地址
 * @param {string|null} [params.videoUrl] 录像地址
 * @returns {object} 执行结果消息
 */
export function buildFailureResult({
                                       executionId,
                                       startedAt,
                                       errorMessage,
                                       steps = [],
                                       failedStep = null,
                                       screenshotUrl = null,
                                       videoUrl = null,
                                   }) {
    return buildResultMessage({
        executionId,
        status: EXECUTION_STATUS.ERROR,
        startTime: formatLocalDateTime(startedAt),
        endTime: formatLocalDateTime(new Date()),
        durationMs: Date.now() - startedAt.getTime(),
        failedStep,
        errorMessage,
        steps,
        screenshotUrl,
        videoUrl,
    })
}

/**
 * 构造取消结果
 *
 * @param {object} params 结果参数
 * @param {number|null} params.executionId 执行记录 ID
 * @param {Date} params.startedAt 开始时间
 * @param {object[]} [params.steps] 已执行步骤
 * @param {string|null} [params.screenshotUrl] 截图地址
 * @param {string|null} [params.videoUrl] 录像地址
 * @returns {object} 执行结果消息
 */
export function buildCancelledResult({
                                         executionId,
                                         startedAt,
                                         steps = [],
                                         screenshotUrl = null,
                                         videoUrl = null,
                                     }) {
    return buildResultMessage({
        executionId,
        status: EXECUTION_STATUS.CANCELLED,
        startTime: formatLocalDateTime(startedAt),
        endTime: formatLocalDateTime(new Date()),
        durationMs: Date.now() - startedAt.getTime(),
        failedStep: null,
        errorMessage: '用例已被取消',
        steps,
        screenshotUrl,
        videoUrl,
    })
}

/**
 * 构造单步调试事件消息
 * 仅携带调试扩展字段，不产生任务执行记录数据
 *
 * @param {object} params 事件参数
 * @param {number|null} params.executionId 执行记录 ID
 * @param {number|null} params.debugSessionId 调试会话 ID
 * @param {string} params.debugEvent 调试事件
 * @param {number|null} [params.stepOrder] 当前步骤序号
 * @param {string|null} [params.screenshot] 当前步骤截图 Base64
 * @param {string|null} [params.errorMessage] 错误信息
 * @returns {object} 调试事件消息
 */
export function buildDebugEvent({
                                    executionId,
                                    debugSessionId,
                                    debugEvent,
                                    stepOrder = null,
                                    screenshot = null,
                                    errorMessage = null,
                                }) {
    return {
        executionId: executionId ?? null,
        debugSessionId: debugSessionId ?? null,
        debugEvent,
        stepOrder: stepOrder ?? null,
        screenshot: screenshot ?? null,
        errorMessage: errorMessage ?? null,
    }
}

/**
 * 构造执行结果消息
 *
 * @param {object} params 结果参数
 * @param {number|null} params.executionId 执行记录 ID
 * @param {string} params.status 执行状态
 * @param {string} params.startTime 开始时间
 * @param {string} params.endTime 结束时间
 * @param {number} params.durationMs 耗时
 * @param {number|null} params.failedStep 失败步骤
 * @param {string|null} params.errorMessage 错误信息
 * @param {object[]} params.steps 步骤结果
 * @param {string|null} [params.screenshotUrl] 截图地址
 * @param {string|null} [params.videoUrl] 录像地址
 * @returns {object} 执行结果消息
 */
export function buildResultMessage({
                                       executionId,
                                       status,
                                       startTime,
                                       endTime,
                                       durationMs,
                                       failedStep,
                                       errorMessage,
                                       steps,
                                       screenshotUrl = null,
                                       videoUrl = null,
                                   }) {
    return {
        executionId: executionId ?? null,
        status,
        startTime,
        endTime,
        durationMs,
        failedStep: failedStep ?? null,
        errorMessage: errorMessage ?? null,
        screenshotUrl,
        videoUrl,
        steps: (steps ?? []).map(buildStepResult),
    }
}
