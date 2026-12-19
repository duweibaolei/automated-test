/**
 * 环境变量读取工具
 * 统一处理整数、布尔和字符串配置及缺省值
 *
 * @Author ByDWL
 */

const TRUE_VALUES = Object.freeze(['1', 'true', 'TRUE', 'yes', 'on'])

/**
 * 读取整数环境变量
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @param {string} name 变量名
 * @param {number} fallback 缺省值
 * @returns {number} 整数值
 */
export function readInt(env, name, fallback) {
    const raw = env[name]
    if (raw === undefined || raw === '') {
        return fallback
    }
    const parsed = Number.parseInt(raw, 10)
    return Number.isNaN(parsed) ? fallback : parsed
}

/**
 * 读取布尔环境变量
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @param {string} name 变量名
 * @param {boolean} fallback 缺省值
 * @returns {boolean} 布尔值
 */
export function readBool(env, name, fallback) {
    const raw = env[name]
    if (raw === undefined || raw === '') {
        return fallback
    }
    return TRUE_VALUES.includes(raw)
}

/**
 * 读取字符串环境变量
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @param {string} name 变量名
 * @param {string} fallback 缺省值
 * @returns {string} 字符串值
 */
export function readString(env, name, fallback) {
    const raw = env[name]
    return raw === undefined || raw === '' ? fallback : raw
}
