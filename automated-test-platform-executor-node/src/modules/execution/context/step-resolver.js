/**
 * 执行步骤解析
 * 将原始步骤映射为执行步骤，解析动作值与断言值中的变量占位符
 *
 * @Author ByDWL
 */

import {resolveActionValue, resolveText} from './variables/variable-resolver.js'

/**
 * 解析全部执行步骤
 *
 * @param {object[]} steps 原始步骤列表
 * @param {string} baseUrl 环境基础地址
 * @param {Map<string, unknown>} values 变量表
 * @returns {object[]} 解析后的步骤列表
 */
export function resolveSteps(steps, baseUrl, values) {
    return steps.map((step) => ({
        stepOrder: step.stepOrder,
        elementId: step.elementId ?? null,
        actionType: step.actionType,
        actionValue: resolveActionValue(step, baseUrl, values),
        assertType: step.assertType ?? null,
        assertValue: resolveText(step.assertValue, values),
        waitTimeout: step.waitTimeout,
        description: step.description ?? null,
        locatorType: step.locatorType ?? null,
        locatorValue: step.locatorValue ?? null,
        backupLocatorType: step.backupLocatorType ?? null,
        backupLocatorValue: step.backupLocatorValue ?? null,
    }))
}
