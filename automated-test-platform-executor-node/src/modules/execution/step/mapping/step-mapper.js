/**
 * 步骤动作映射
 * 将已解析的步骤转换为导航、动作、断言或不支持描述，不直接调用浏览器 API
 *
 * @Author ByDWL
 */

import {ASSERT_TYPE, DEFAULT_STEP_TIMEOUT_MS, LOCATOR_STRATEGY, STEP_KIND,} from '../../../../constants/index.js'
import {ACTION_ALIASES, ASSERT_TYPE_ALIASES, LOCATOR_REQUIREMENT,} from './step-mapping-config.js'

/**
 * 判断是否具备可用的元素定位
 *
 * @param {object} step 步骤
 * @returns {boolean} 是否具备
 */
export function hasLocator(step) {
    return Boolean(step?.locatorValue) && Boolean(step?.locatorType)
}

/**
 * 归一化断言类型
 *
 * @param {unknown} assertType 原始断言类型
 * @returns {string|null} 归一化结果
 */
export function normalizeAssertType(assertType) {
    if (typeof assertType !== 'string' || !assertType) {
        return null
    }
    return ASSERT_TYPE_ALIASES[assertType] ?? assertType
}

/**
 * 读取步骤超时，非法或非正数回退缺省值
 *
 * @param {object} step 步骤
 * @param {number} defaultTimeout 缺省超时
 * @returns {number} 超时毫秒
 */
function resolveTimeout(step, defaultTimeout) {
    const waitTimeout = step?.waitTimeout
    return Number.isFinite(Number(waitTimeout)) && Number(waitTimeout) > 0
        ? Number(waitTimeout)
        : defaultTimeout
}

/**
 * 构建主定位描述
 *
 * @param {object} step 步骤
 * @returns {object} 定位描述
 */
export function buildLocatorSpec(step) {
    return {
        type: step.locatorType,
        value: step.locatorValue,
        source: LOCATOR_STRATEGY.PRIMARY,
    }
}

/**
 * 构建备份定位描述
 *
 * @param {object} step 步骤
 * @returns {object|null} 定位描述
 */
export function buildBackupLocatorSpec(step) {
    if (!step?.backupLocatorType || !step?.backupLocatorValue) {
        return null
    }
    return {
        type: step.backupLocatorType,
        value: step.backupLocatorValue,
        source: LOCATOR_STRATEGY.BACKUP,
    }
}

/**
 * 构建主备定位集合
 *
 * @param {object} step 步骤
 * @returns {{primary: object, backup: object|null}} 定位集合
 */
function buildLocators(step) {
    return {
        primary: hasLocator(step) ? buildLocatorSpec(step) : null,
        backup: hasLocator(step) ? buildBackupLocatorSpec(step) : null,
    }
}

/**
 * 构建不支持动作描述
 *
 * @param {string} actionType 动作类型
 * @param {number} timeout 超时
 * @param {string} reason 原因
 * @returns {object} 动作描述
 */
function unsupported(actionType, timeout, reason) {
    return {
        kind: STEP_KIND.UNSUPPORTED,
        actionType,
        timeout,
        reason,
    }
}

/**
 * 映射导航步骤
 *
 * @param {object} step 步骤
 * @param {string} actionType 动作类型
 * @param {number} timeout 超时
 * @returns {object} 动作描述
 */
function mapNavigate(step, actionType, timeout) {
    return {
        kind: STEP_KIND.NAVIGATE,
        actionType,
        url: step.actionValue,
        timeout,
    }
}

/**
 * 映射断言步骤
 *
 * @param {object} step 步骤
 * @param {object} mapping 动作配置
 * @param {string} actionType 动作类型
 * @param {number} timeout 超时
 * @returns {object} 动作描述
 */
function mapAssertion(step, mapping, actionType, timeout) {
    const assertType = normalizeAssertType(
        mapping.assertType ?? step.assertType,
    )
    if (!assertType) {
        return unsupported(
            actionType,
            timeout,
            `断言类型缺失 actionType=${actionType}`,
        )
    }
    const needsLocator = assertType !== ASSERT_TYPE.URL_CONTAINS
    if (needsLocator && !hasLocator(step)) {
        return unsupported(
            actionType,
            timeout,
            `断言语义缺少元素定位 step=${step.stepOrder}`,
        )
    }
    const locators = buildLocators(step)
    return {
        kind: STEP_KIND.ASSERT,
        actionType,
        assertType,
        expected: step.assertValue,
        timeout,
        locator: needsLocator ? locators.primary : null,
        backupLocator: needsLocator ? locators.backup : null,
    }
}

/**
 * 映射普通动作步骤
 *
 * @param {object} step 步骤
 * @param {object} mapping 动作配置
 * @param {string} actionType 动作类型
 * @param {number} timeout 超时
 * @returns {object} 动作描述
 */
function mapAction(step, mapping, actionType, timeout) {
    const action = mapping.action
    const locatorRequirement =
        mapping.locator ?? LOCATOR_REQUIREMENT.NONE
    if (
        locatorRequirement === LOCATOR_REQUIREMENT.REQUIRED &&
        !hasLocator(step)
    ) {
        return unsupported(
            actionType,
            timeout,
            `动作缺少元素定位 step=${step.stepOrder}`,
        )
    }
    const locators = buildLocators(step)
    return {
        kind: STEP_KIND.ACTION,
        action,
        actionType,
        value: mapping.requiresValue ? step.actionValue : null,
        timeout,
        locator: locators.primary,
        backupLocator: locators.backup,
    }
}

/**
 * 映射单个步骤
 *
 * @param {object} step 已解析入参的步骤
 * @param {object} [options] 选项
 * @param {number} [options.defaultStepTimeoutMs] 缺省超时
 * @returns {object} 动作描述
 */
export function mapStep(step, options = {}) {
    const defaultTimeout =
        options.defaultStepTimeoutMs ?? DEFAULT_STEP_TIMEOUT_MS
    const timeout = resolveTimeout(step, defaultTimeout)
    const actionType = step?.actionType
    const mapping = ACTION_ALIASES[actionType]
    if (!mapping) {
        return unsupported(
            actionType,
            timeout,
            `不支持的动作类型 actionType=${actionType}`,
        )
    }
    if (mapping.kind === STEP_KIND.NAVIGATE) {
        return mapNavigate(step, actionType, timeout)
    }
    if (mapping.kind === STEP_KIND.ASSERT) {
        return mapAssertion(step, mapping, actionType, timeout)
    }
    if (mapping.kind === STEP_KIND.LOGIN) {
        return {
            kind: STEP_KIND.LOGIN,
            actionType,
            timeout,
        }
    }
    return mapAction(step, mapping, actionType, timeout)
}

/**
 * 汇总支持的动作类型，供校验与文档复用
 *
 * @returns {string[]} 支持的动作类型
 */
export function supportedActionTypes() {
    return Object.keys(ACTION_ALIASES)
}
