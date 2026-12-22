/**
 * 执行域 URL 工具
 * 统一绝对地址判断与基础地址拼接，供变量解析、登录动作与产物上传复用
 *
 * @Author ByDWL
 */

const ABSOLUTE_URL_PATTERN = /^https?:\/\//i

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
    if (!baseUrl) {
        return String(path)
    }
    return `${String(baseUrl).replace(/\/+$/, '')}/${String(path).replace(/^\/+/, '')}`
}
