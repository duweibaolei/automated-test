/**
 * 变量占位符与导航地址解析
 * 占位符固定为 ${key}，缺失键或 null 值保持原样，禁止用空串替换
 *
 * @Author ByDWL
 */

import {ACTION_TYPE} from '../../../constants/index.js'

const PLACEHOLDER_PATTERN = /\$\{([A-Za-z0-9_.-]+)\}/g
const ABSOLUTE_URL_PATTERN = /^https?:\/\//i

/**
 * 提取文本中的占位符键
 *
 * @param {unknown} text 待分析文本
 * @returns {string[]} 占位符键
 */
export function extractPlaceholders(text) {
    if (typeof text !== 'string') {
        return []
    }
    return [...text.matchAll(PLACEHOLDER_PATTERN)].map((match) => match[1])
}

/**
 * 替换文本中的占位符
 *
 * @param {unknown} text 原始文本
 * @param {Map<string, unknown>} values 变量表
 * @returns {unknown} 解析后的文本
 */
export function resolveText(text, values) {
    if (typeof text !== 'string') {
        return text ?? null
    }
    return text.replace(PLACEHOLDER_PATTERN, (match, key) => {
        if (!values.has(key)) {
            return match
        }
        const value = values.get(key)
        return value === null || value === undefined ? match : String(value)
    })
}

/**
 * 判断是否为绝对地址
 *
 * @param {unknown} text 待判断文本
 * @returns {boolean} 是否绝对地址
 */
export function isAbsoluteUrl(text) {
    return typeof text === 'string' && ABSOLUTE_URL_PATTERN.test(text)
}

/**
 * 判断步骤是否需要 baseUrl 拼接
 *
 * @param {object} step 步骤
 * @returns {boolean} 是否需要 baseUrl
 */
export function needsBaseUrl(step) {
    return (
        step?.actionType === ACTION_TYPE.NAVIGATE &&
        typeof step.actionValue === 'string' &&
        !isAbsoluteUrl(step.actionValue)
    )
}

/**
 * 拼接基础 URL 与相对路径
 *
 * @param {string} baseUrl 基础 URL
 * @param {string} path 相对路径
 * @returns {string} 完整地址
 */
export function joinUrl(baseUrl, path) {
    if (!path) {
        return baseUrl
    }
    return `${String(baseUrl).replace(/\/+$/, '')}/${String(path).replace(/^\/+/, '')}`
}

/**
 * 解析导航地址
 *
 * @param {object} step 步骤
 * @param {string} baseUrl 基础 URL
 * @param {Map<string, unknown>} values 变量表
 * @returns {string|null} 解析后的地址
 */
export function resolveNavigationUrl(step, baseUrl, values) {
    const text = resolveText(step.actionValue, values)
    if (needsBaseUrl(step) && baseUrl) {
        return joinUrl(baseUrl, text)
    }
    return text
}

/**
 * 解析动作入参
 *
 * @param {object} step 步骤
 * @param {string} baseUrl 基础 URL
 * @param {Map<string, unknown>} values 变量表
 * @returns {string|null} 解析后的动作入参
 */
export function resolveActionValue(step, baseUrl, values) {
    if (step?.actionType === ACTION_TYPE.NAVIGATE) {
        return resolveNavigationUrl(step, baseUrl, values)
    }
    return resolveText(step?.actionValue, values)
}
