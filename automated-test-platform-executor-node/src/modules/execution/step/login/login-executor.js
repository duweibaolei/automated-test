/**
 * 登录动作执行器
 * 按执行指令下发的字典登录配置调用目标系统登录接口，提取令牌并写入浏览器本地存储
 *
 * @Author ByDWL
 */

import {toErrorReason} from '../../../../shared/error-message.js'
import {isAbsoluteUrl, joinUrl} from '../../shared/url.js'

const PLACEHOLDER_PATTERN = /\{(username|password)\}/g
const DEFAULT_METHOD = 'POST'
const DEFAULT_CONTENT_TYPE = 'application/json'
const DEFAULT_TIMEOUT_MS = 15000

/**
 * 替换请求模板中的账号密码占位符
 *
 * @param {unknown} template 模板值
 * @param {object} account 测试账号
 * @returns {unknown} 替换结果
 */
function substituteTemplate(template, account) {
    if (typeof template !== 'string') {
        return template
    }
    return template.replace(PLACEHOLDER_PATTERN, (match, key) => {
        const value = account?.[key]
        return typeof value === 'string' ? value : match
    })
}

/**
 * 构建登录请求体
 *
 * @param {object} requestFields 请求字段模板
 * @param {object} account 测试账号
 * @returns {object} 请求体
 */
function buildRequestBody(requestFields, account) {
    const body = {}
    for (const [key, value] of Object.entries(requestFields ?? {})) {
        body[key] = substituteTemplate(value, account)
    }
    return body
}

/**
 * 按点号路径读取响应中的令牌
 *
 * @param {unknown} payload 响应 JSON
 * @param {string} jsonPath 令牌 JSON 路径
 * @returns {string|null} 令牌文本
 */
function readToken(payload, jsonPath) {
    if (typeof jsonPath !== 'string' || !jsonPath) {
        return null
    }
    let current = payload
    for (const segment of jsonPath.split('.')) {
        if (current === null || current === undefined || typeof current !== 'object') {
            return null
        }
        current = current[segment]
    }
    return typeof current === 'string' && current ? current : null
}

/**
 * 解析登录接口完整地址
 *
 * @param {string} baseUrl 环境基础地址
 * @param {string} loginPath 登录接口路径
 * @returns {string} 完整地址
 */
function resolveLoginUrl(baseUrl, loginPath) {
    if (isAbsoluteUrl(loginPath)) {
        return loginPath
    }
    if (typeof baseUrl !== 'string' || !baseUrl) {
        throw new Error('登录失败：缺少 baseUrl 且登录接口路径不是绝对地址')
    }
    return joinUrl(baseUrl, loginPath)
}

/**
 * 校验登录配置完整性
 *
 * @param {object} loginConfig 登录配置
 */
function validateConfig(loginConfig) {
    if (!loginConfig || typeof loginConfig !== 'object') {
        throw new Error('登录失败：执行指令未下发登录配置')
    }
    const {loginPath, requestFields, tokenJsonPath, frontendTokenStorageKey, testUser} = loginConfig
    const missing = []
    if (typeof loginPath !== 'string' || !loginPath) {
        missing.push('loginPath')
    }
    if (!requestFields || typeof requestFields !== 'object' || Object.keys(requestFields).length === 0) {
        missing.push('requestFields')
    }
    if (typeof tokenJsonPath !== 'string' || !tokenJsonPath) {
        missing.push('tokenJsonPath')
    }
    if (typeof frontendTokenStorageKey !== 'string' || !frontendTokenStorageKey) {
        missing.push('frontendTokenStorageKey')
    }
    if (!testUser || typeof testUser.username !== 'string' || !testUser.username ||
        typeof testUser.password !== 'string') {
        missing.push('testUser')
    }
    if (missing.length > 0) {
        throw new Error(`登录失败：登录配置缺失字段 ${missing.join(', ')}`)
    }
}

/**
 * 创建登录动作执行器
 *
 * @param {object} params 依赖
 * @param {object} params.page Playwright 页面对象
 * @param {object} params.log 日志器
 * @param {object|null} params.loginConfig 目标系统登录配置
 * @param {string|null} params.baseUrl 环境基础地址
 * @param {number} [params.timeoutMs] 登录请求超时
 * @returns {object} 登录执行器
 */
export function createLoginExecutor({
                                        page,
                                        log,
                                        loginConfig = null,
                                        baseUrl = null,
                                        timeoutMs = DEFAULT_TIMEOUT_MS,
                                    }) {
    /**
     * 调用登录接口并把令牌写入浏览器本地存储
     *
     * @returns {Promise<object>} 步骤执行结果补充
     */
    async function execute() {
        validateConfig(loginConfig)
        const {
            loginPath,
            method = DEFAULT_METHOD,
            contentType = DEFAULT_CONTENT_TYPE,
            requestFields,
            tokenJsonPath,
            frontendTokenStorageKey,
            testUser,
        } = loginConfig
        const url = resolveLoginUrl(baseUrl, loginPath)
        const body = buildRequestBody(requestFields, testUser)
        let response
        try {
            response = await fetch(url, {
                method: String(method).toUpperCase(),
                headers: {'Content-Type': contentType},
                body: JSON.stringify(body),
                signal: AbortSignal.timeout(timeoutMs),
            })
        } catch (error) {
            throw new Error(`登录接口请求失败：${toErrorReason(error)}`)
        }
        if (!response.ok) {
            throw new Error(`登录接口返回异常状态：${response.status}`)
        }
        let payload
        try {
            payload = await response.json()
        } catch (error) {
            throw new Error('登录接口响应不是合法 JSON')
        }
        const token = readToken(payload, tokenJsonPath)
        if (!token) {
            throw new Error(`登录响应未解析到令牌：tokenJsonPath=${tokenJsonPath}`)
        }
        await page.addInitScript(({key, value}) => {
            try {
                window.localStorage.setItem(key, value)
            } catch (ignored) {
                // 存储不可用时由后续页面访问暴露问题
            }
        }, {key: frontendTokenStorageKey, value: token})
        log.info('登录成功，令牌已写入浏览器本地存储', {
            storageKey: frontendTokenStorageKey,
            tokenJsonPath,
        })
        return {}
    }

    return {execute}
}
