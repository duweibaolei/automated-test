/**
 * 执行变量表构建
 * variables 打底，caseData 覆盖同名键，并收集敏感变量键
 *
 * @Author ByDWL
 */

import {decryptIfNeeded} from './secret-cipher.js'

/**
 * 构建变量表
 * undefined 统一记为 null，带密文前缀的变量在此解密
 *
 * @param {object} message 执行指令消息
 * @returns {Map<string, unknown>} 变量表
 */
export function buildVariableTable(message) {
    const values = new Map()
    for (const variable of message?.variables ?? []) {
        if (variable && typeof variable.key === 'string' && variable.key) {
            values.set(variable.key, decryptIfNeeded(variable.value) ?? null)
        }
    }
    for (const [key, value] of Object.entries(message?.caseData ?? {})) {
        values.set(key, value === undefined ? null : value)
    }
    return values
}

/**
 * 收集敏感变量键，用于日志与结果脱敏
 *
 * @param {object} message 执行指令消息
 * @returns {Set<string>} 敏感键集合
 */
export function collectSecretKeys(message) {
    const keys = new Set()
    for (const variable of message?.variables ?? []) {
        if (
            variable &&
            variable.secret === true &&
            typeof variable.key === 'string'
        ) {
            keys.add(variable.key)
        }
    }
    return keys
}

/**
 * 构建预检与执行共用的变量上下文
 * 一次解密同时得到变量表与敏感键，预检成功后由执行编排复用，避免重复解密
 *
 * @param {object} message 执行指令消息
 * @returns {{values: Map<string, unknown>, secretKeys: Set<string>}} 变量上下文
 */
export function buildExecutionContext(message) {
    return {
        values: buildVariableTable(message),
        secretKeys: collectSecretKeys(message),
    }
}
