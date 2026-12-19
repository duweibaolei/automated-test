/**
 * 浏览器运行常量
 * 维护浏览器引擎、视口、超时与空闲回收缺省值
 *
 * @Author ByDWL
 */

export const BROWSER_TYPE = Object.freeze({
    CHROMIUM: 'chromium',
    FIREFOX: 'firefox',
    WEBKIT: 'webkit',
})

export const DEFAULT_BROWSER_TYPE = BROWSER_TYPE.CHROMIUM
export const DEFAULT_BROWSER_HEADLESS = true
export const DEFAULT_BROWSER_IDLE_TIMEOUT_MS = 300000
export const DEFAULT_STEP_TIMEOUT_MS = 30000
export const DEFAULT_NAVIGATION_TIMEOUT_MS = 30000
export const DEFAULT_VIEWPORT_WIDTH = 1366
export const DEFAULT_VIEWPORT_HEIGHT = 768
// 与真实用户访问保持一致的证书校验口径，需要忽略时显式配置
export const DEFAULT_BROWSER_IGNORE_HTTPS_ERRORS = false
export const DEFAULT_VIDEO_PATH_TIMEOUT_MS = 10000
export const MIN_IDLE_RECLAIM_INTERVAL_MS = 1000
export const MAX_IDLE_RECLAIM_INTERVAL_MS = 60000
export const MAX_WITHOUT_LOCATOR_WAIT_MS = 60000
export const DEFAULT_PRESS_KEY = 'Enter'
export const SCREENSHOT_FORMAT = 'png'

export const LOCATOR_WAIT_STATE = Object.freeze({
    VISIBLE: 'visible',
    ATTACHED: 'attached',
})
