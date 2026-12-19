/**
 * 页面截图
 * 截图失败只记录告警，不阻断调试推进或执行结果回传
 *
 * @Author ByDWL
 */

import {BUFFER_ENCODING, SCREENSHOT_FORMAT} from '../../constants/index.js'
import {toErrorText} from '../../shared/error-message.js'

/**
 * 抓取页面截图
 *
 * @param {object} params 依赖
 * @param {object} params.page Playwright 页面对象
 * @param {object} params.log 日志器
 * @param {object} params.fields 日志字段
 * @param {string} params.failureMessage 失败日志正文
 * @param {boolean} [params.asBase64] 是否返回 Base64
 * @returns {Promise<Buffer|string|null>} 截图内容
 */
export async function capturePageScreenshot({
                                                page,
                                                log,
                                                fields,
                                                failureMessage,
                                                asBase64 = false,
                                            }) {
    if (!page || typeof page.screenshot !== 'function') {
        return null
    }
    try {
        const buffer = await page.screenshot({type: SCREENSHOT_FORMAT})
        if (!Buffer.isBuffer(buffer)) {
            return null
        }
        return asBase64 ? buffer.toString(BUFFER_ENCODING.BASE64) : buffer
    } catch (error) {
        log.warn(failureMessage, {
            ...fields,
            reason: toErrorText(error),
        })
        return null
    }
}
