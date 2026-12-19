/**
 * 异常文本转换
 * 统一提取异常首行并限制长度，避免回传堆栈和超长错误
 *
 * @Author ByDWL
 */

import {TEXT_LIMIT} from '../constants/index.js'

/**
 * 提取可读异常文本，不截断也不改变换行
 *
 * @param {unknown} error 异常
 * @returns {string} 异常文本
 */
export function toErrorText(error) {
    return error instanceof Error ? error.message : String(error)
}

/**
 * 提取异常首行原因，不限制长度
 *
 * @param {unknown} error 异常
 * @returns {string} 异常首行
 */
export function toErrorReason(error) {
    return toErrorText(error).split('\n')[0]
}

/**
 * 提取可读错误信息并限制最大长度
 *
 * @param {unknown} error 异常
 * @returns {string} 错误信息
 */
export function toErrorMessage(error) {
    return toErrorReason(error).slice(0, TEXT_LIMIT.ERROR_MESSAGE)
}
