/**
 * 浏览器引擎选择
 * 未识别的浏览器类型回退 Chromium，保持节点兼容旧指令
 *
 * @Author ByDWL
 */

import {chromium, firefox, webkit} from 'playwright'

import {BROWSER_TYPE} from '../../constants/index.js'

const ENGINES = Object.freeze({
    [BROWSER_TYPE.CHROMIUM]: chromium,
    [BROWSER_TYPE.FIREFOX]: firefox,
    [BROWSER_TYPE.WEBKIT]: webkit,
})

/**
 * 解析受支持的浏览器类型
 *
 * @param {string} browserType 原始浏览器类型
 * @returns {string} 实际类型
 */
export function resolveBrowserType(browserType) {
    return ENGINES[browserType] ? browserType : BROWSER_TYPE.CHROMIUM
}

/**
 * 获取浏览器启动引擎
 *
 * @param {string} browserType 浏览器类型
 * @returns {object} Playwright 浏览器引擎
 */
export function getBrowserEngine(browserType) {
    return ENGINES[resolveBrowserType(browserType)]
}
