/**
 * 浏览器配置
 * 加载引擎、无头模式、空闲回收和步骤导航超时
 *
 * @Author ByDWL
 */

import {
    DEFAULT_BROWSER_HEADLESS,
    DEFAULT_BROWSER_IDLE_TIMEOUT_MS,
    DEFAULT_BROWSER_IGNORE_HTTPS_ERRORS,
    DEFAULT_BROWSER_TYPE,
    DEFAULT_NAVIGATION_TIMEOUT_MS,
    DEFAULT_STEP_TIMEOUT_MS,
    DEFAULT_VIDEO_PATH_TIMEOUT_MS,
    ENV_KEYS,
} from '../../../constants/index.js'
import {readBool, readInt, readString} from '../../env-reader.js'

/**
 * 加载浏览器配置
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @returns {object} 浏览器配置
 */
export function loadBrowserConfig(env) {
    return {
        type: readString(env, ENV_KEYS.EXEC_BROWSER_TYPE, DEFAULT_BROWSER_TYPE),
        headless: readBool(
            env,
            ENV_KEYS.EXEC_BROWSER_HEADLESS,
            DEFAULT_BROWSER_HEADLESS,
        ),
        idleTimeoutMs: readInt(
            env,
            ENV_KEYS.EXEC_BROWSER_IDLE_TIMEOUT_MS,
            DEFAULT_BROWSER_IDLE_TIMEOUT_MS,
        ),
        defaultStepTimeoutMs: readInt(
            env,
            ENV_KEYS.EXEC_DEFAULT_STEP_TIMEOUT_MS,
            DEFAULT_STEP_TIMEOUT_MS,
        ),
        navigationTimeoutMs: readInt(
            env,
            ENV_KEYS.EXEC_NAVIGATION_TIMEOUT_MS,
            DEFAULT_NAVIGATION_TIMEOUT_MS,
        ),
        // 默认不忽略证书错误，与被测系统真实访问行为一致
        ignoreHttpsErrors: readBool(
            env,
            ENV_KEYS.EXEC_BROWSER_IGNORE_HTTPS_ERRORS,
            DEFAULT_BROWSER_IGNORE_HTTPS_ERRORS,
        ),
        videoPathTimeoutMs: readInt(
            env,
            ENV_KEYS.EXEC_VIDEO_PATH_TIMEOUT_MS,
            DEFAULT_VIDEO_PATH_TIMEOUT_MS,
        ),
    }
}
