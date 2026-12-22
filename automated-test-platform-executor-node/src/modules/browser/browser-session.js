/**
 * 浏览器执行会话
 * 为单次执行创建独立上下文与页面，封装关闭、录像路径读取与初始化失败清理
 *
 * @Author ByDWL
 */

import {
    DEFAULT_BROWSER_IGNORE_HTTPS_ERRORS,
    DEFAULT_VIDEO_PATH_TIMEOUT_MS,
    DEFAULT_VIEWPORT_HEIGHT,
    DEFAULT_VIEWPORT_WIDTH,
} from '../../constants/index.js'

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
 * 打开一次浏览器执行会话
 *
 * @param {object} params 依赖与参数
 * @param {object} params.browser 已连接的浏览器实例
 * @param {string} params.browserType 浏览器类型
 * @param {number} [params.viewportWidth] 视口宽度
 * @param {number} [params.viewportHeight] 视口高度
 * @param {boolean} [params.ignoreHttpsErrors] 是否忽略证书错误
 * @param {number} [params.videoPathTimeoutMs] 读取录像路径超时
 * @param {boolean} [params.recordVideo] 是否录制视频
 * @param {string} [params.videoDir] 录像输出目录
 * @param {Function} params.onClose 会话关闭后的引用释放回调
 * @param {object} params.log 日志器
 * @returns {Promise<object>} 执行会话
 */
export async function openBrowserSession({
                                             browser,
                                             browserType,
                                             viewportWidth = DEFAULT_VIEWPORT_WIDTH,
                                             viewportHeight = DEFAULT_VIEWPORT_HEIGHT,
                                             ignoreHttpsErrors = DEFAULT_BROWSER_IGNORE_HTTPS_ERRORS,
                                             videoPathTimeoutMs = DEFAULT_VIDEO_PATH_TIMEOUT_MS,
                                             recordVideo = false,
                                             videoDir = null,
                                             onClose,
                                             log,
                                         }) {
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
                    onClose?.()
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
                        browserType,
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
                    browserType,
                    reason: closeError.message,
                })
            }
        }
        throw error
    }
}
