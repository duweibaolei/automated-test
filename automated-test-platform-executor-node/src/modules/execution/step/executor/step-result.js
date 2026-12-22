/**
 * 步骤执行结果构建
 * 统一初始化步骤字段并补充耗时，避免各执行分支重复拼装
 *
 * @Author ByDWL
 */

/**
 * 创建步骤基础结果
 *
 * @param {object} step 原始步骤
 * @returns {object} 基础结果
 */
export function createStepBaseResult(step) {
    return {
        stepOrder: step.stepOrder,
        actionType: step.actionType,
        assertType: step.assertType ?? null,
        assertPassed: null,
        actualValue: null,
        durationMs: 0,
        errorMessage: null,
        locatorUsed: null,
    }
}

/**
 * 补充步骤耗时
 *
 * @param {object} result 步骤结果
 * @param {number} startedAt 开始时间戳
 * @returns {object} 带耗时的结果
 */
export function withDuration(result, startedAt) {
    return {...result, durationMs: Date.now() - startedAt}
}

/**
 * 判断是否为断言动作
 *
 * @param {object} step 步骤
 * @returns {boolean} 是否断言
 */
export function isAssertAction(step) {
    return (
        typeof step?.actionType === 'string' &&
        step.actionType.toLowerCase().includes('assert')
    )
}
