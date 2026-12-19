/**
 * 浏览器生命周期管理
 * 按浏览器类型复用 browser 实例，每次执行独立创建 context/page，空闲超时自动回收
 *
 * @Author ByDWL
 */

import {
    DEFAULT_BROWSER_HEADLESS,
    DEFAULT_BROWSER_IDLE_TIMEOUT_MS,
    DEFAULT_BROWSER_IGNORE_HTTPS_ERRORS,
    DEFAULT_VIDEO_PATH_TIMEOUT_MS,
    DEFAULT_VIEWPORT_HEIGHT,
    DEFAULT_VIEWPORT_WIDTH,
    MAX_IDLE_RECLAIM_INTERVAL_MS,
    MIN_IDLE_RECLAIM_INTERVAL_MS,
} from '../../constants/index.js'
import {getBrowserEngine, resolveBrowserType} from './browser-engine.js'

/**
 * 为异步操作增加超时，超时后拒绝并清理定时器
 *
 * @param {Promise} promise 原始操作
 * @param {number} timeoutMs 超时时间
 * @param {string} message 超时错误信息
 * @returns {Promise} 原操作结果
 */
function withTimeout(promise, timeoutMs, message) {
    let timer = null
    const timeout = new Promise((_resolve, reject) => {
        // 定时器不 unref: 读录像发生在收尾阶段，必须保证超时能触发并清理
        timer = setTimeout(() => reject(new Error(message)), timeoutMs)
    })
    return Promise.race([promise, timeout]).finally(() => {
        if (timer) {
            clearTimeout(timer)
        }
    })
}

/**
 * 创建浏览器管理器
 *
 * @param {object} params 依赖
 * @param {boolean} [params.headless] 是否无头
 * @param {number} [params.idleTimeoutMs] 空闲回收时间
 * @param {boolean} [params.ignoreHttpsErrors] 是否忽略证书错误
 * @param {number} [params.videoPathTimeoutMs] 读取录像路径超时
 * @param {object} params.log 日志器
 * @param {Function} [params.engineProvider] 浏览器引擎提供器
 * @returns {object} 浏览器管理器
 */
export function createBrowserManager({
                                         headless = DEFAULT_BROWSER_HEADLESS,
                                         idleTimeoutMs = DEFAULT_BROWSER_IDLE_TIMEOUT_MS,
                                         ignoreHttpsErrors = DEFAULT_BROWSER_IGNORE_HTTPS_ERRORS,
                                         videoPathTimeoutMs = DEFAULT_VIDEO_PATH_TIMEOUT_MS,
                                         log,
                                         engineProvider = getBrowserEngine,
                                     }) {
    /** @type {Map<string, {browser: object, lastUsedAt: number, sessions: number}>} */
    const browsers = new Map()
    let closing = false
    let idleTimer = null

    /**
     * 获取可用浏览器并增加会话引用
     *
     * @param {string} browserType 浏览器类型
     * @returns {Promise<{browser: object, type: string}>} 浏览器实例与实际类型
     */
    async function acquireBrowser(browserType) {
        if (closing) {
            throw new Error('节点正在关闭，拒绝新的浏览器会话')
        }
        const type = resolveBrowserType(browserType)
        let entry = browsers.get(type)
        if (!entry || !entry.browser.isConnected()) {
            const browser = await engineProvider(type).launch({headless})
            entry = {browser, lastUsedAt: Date.now(), sessions: 0}
            browsers.set(type, entry)
            log.info('浏览器已启动', {browserType: type, headless})
        }
        entry.lastUsedAt = Date.now()
        entry.sessions += 1
        return {browser: entry.browser, type}
    }

    /**
     * 释放浏览器会话引用
     *
     * @param {string} browserType 浏览器类型
     */
    function releaseBrowser(browserType) {
        const entry = browsers.get(browserType)
        if (entry) {
            entry.lastUsedAt = Date.now()
            entry.sessions = Math.max(0, entry.sessions - 1)
        }
    }

    /**
     * 打开一次执行会话
     *
     * @param {object} params 会话参数
     * @param {string} params.browserType 浏览器类型
     * @param {number} [params.viewportWidth] 视口宽度
     * @param {number} [params.viewportHeight] 视口高度
     * @param {boolean} [params.recordVideo] 是否录制视频
     * @param {string} [params.videoDir] 录像输出目录
     * @returns {Promise<object>} 会话
     */
    async function openSession({
                                   browserType,
                                   viewportWidth = DEFAULT_VIEWPORT_WIDTH,
                                   viewportHeight = DEFAULT_VIEWPORT_HEIGHT,
                                   recordVideo = false,
                                   videoDir = null,
                               }) {
        const {browser, type} = await acquireBrowser(browserType)
        let context = null
        try {
            const contextOptions = {
                viewport: {width: viewportWidth, height: viewportHeight},
                ignoreHTTPSErrors: ignoreHttpsErrors,
            }
            if (recordVideo) {
                contextOptions.recordVideo = {
                    dir: videoDir,
                    size: {width: viewportWidth, height: viewportHeight},
                }
            }
            context = await browser.newContext(contextOptions)
            const page = await context.newPage()
            // 录像句柄必须在关闭上下文后读取路径，否则会等待文件写入完成
            const video =
                recordVideo && typeof page.video === 'function'
                    ? page.video()
                    : null
            let closed = false
            return {
                page,
                close: async () => {
                    if (closed) {
                        return
                    }
                    closed = true
                    try {
                        await context.close()
                    } finally {
                        releaseBrowser(type)
                    }
                },
                videoPath: async () => {
                    if (!video) {
                        return null
                    }
                    try {
                        // 录像文件未及时落盘时不能无限等待，超时按无录像降级
                        return await withTimeout(
                            video.path(),
                            videoPathTimeoutMs,
                            '读取录像文件超时',
                        )
                    } catch (error) {
                        log.warn('读取录像文件失败', {
                            browserType: type,
                            reason: error.message,
                        })
                        return null
                    }
                },
            }
        } catch (error) {
            if (context) {
                try {
                    await context.close()
                } catch (closeError) {
                    log.warn('初始化失败后关闭浏览器上下文异常', {
                        browserType: type,
                        reason: closeError.message,
                    })
                }
            }
            releaseBrowser(type)
            throw error
        }
    }

    /**
     * 回收空闲浏览器
     */
    async function reclaimIdle() {
        const now = Date.now()
        for (const [type, entry] of browsers) {
            if (
                entry.sessions === 0 &&
                now - entry.lastUsedAt >= idleTimeoutMs
            ) {
                browsers.delete(type)
                try {
                    await entry.browser.close()
                    log.info('空闲浏览器已关闭', {browserType: type})
                } catch (error) {
                    log.warn('关闭空闲浏览器失败', {
                        browserType: type,
                        reason: String(error),
                    })
                }
            }
        }
    }

    /**
     * 关闭全部浏览器
     */
    async function closeAll() {
        closing = true
        if (idleTimer) {
            clearInterval(idleTimer)
            idleTimer = null
        }
        for (const [type, entry] of browsers) {
            browsers.delete(type)
            try {
                await entry.browser.close()
                log.info('浏览器已关闭', {browserType: type})
            } catch (error) {
                log.warn('关闭浏览器失败', {
                    browserType: type,
                    reason: String(error),
                })
            }
        }
    }

    /**
     * 启动空闲回收定时器
     */
    function startIdleReclaim() {
        if (idleTimer) {
            return
        }
        const interval = Math.max(
            MIN_IDLE_RECLAIM_INTERVAL_MS,
            Math.min(idleTimeoutMs, MAX_IDLE_RECLAIM_INTERVAL_MS),
        )
        idleTimer = setInterval(() => {
            reclaimIdle().catch((error) => {
                log.warn('空闲回收异常', {reason: String(error)})
            })
        }, interval)
        idleTimer.unref?.()
    }

    /**
     * 读取运行态快照
     *
     * @returns {object} 快照
     */
    function snapshot() {
        return {
            browsers: [...browsers.entries()].map(([type, entry]) => ({
                browserType: type,
                connected: entry.browser.isConnected(),
                sessions: entry.sessions,
                idleMs: Date.now() - entry.lastUsedAt,
            })),
            closing,
        }
    }

    return {openSession, closeAll, startIdleReclaim, snapshot}
}
