/**
 * 执行产物收尾
 * 负责结束截图、关闭浏览器会话、读取录像并上传，任何失败均不阻断结果回传
 *
 * @Author ByDWL
 */

import {ARTIFACT_KIND, SCREENSHOT_FILE_NAME,} from '../../../../constants/index.js'
import {toErrorText} from '../../../../shared/error-message.js'
import {capturePageScreenshot} from '../../../browser/screenshot.js'

/**
 * 创建执行产物处理器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object|null} [params.artifactUploader] 产物上传器
 * @returns {object} 产物处理器
 */
export function createExecutionArtifacts({
                                             config,
                                             log,
                                             artifactUploader = null,
                                         }) {
    /**
     * 上传截图与录像
     *
     * @param {number|null} executionId 执行记录 ID
     * @param {Buffer|null} screenshotBuffer 截图内容
     * @param {string|null} videoPath 录像路径
     * @returns {Promise<{screenshotUrl: string|null, videoUrl: string|null}>} 产物地址
     */
    async function upload(executionId, screenshotBuffer, videoPath) {
        if (!artifactUploader) {
            return {screenshotUrl: null, videoUrl: null}
        }
        const screenshotUrl = screenshotBuffer
            ? await artifactUploader.upload({
                executionId,
                kind: ARTIFACT_KIND.SCREENSHOT,
                buffer: screenshotBuffer,
                fileName: SCREENSHOT_FILE_NAME,
            })
            : null
        const videoUrl = videoPath
            ? await artifactUploader.upload({
                executionId,
                kind: ARTIFACT_KIND.VIDEO,
                filePath: videoPath,
            })
            : null
        return {screenshotUrl, videoUrl}
    }

    /**
     * 抓取执行结束截图
     *
     * @param {object|null} page 页面对象
     * @param {object} fields 日志字段
     * @returns {Promise<Buffer|null>} 截图内容
     */
    async function captureEndScreenshot(page, fields) {
        if (config.screenshot?.enabled === false) {
            return null
        }
        return await capturePageScreenshot({
            page,
            log,
            fields,
            failureMessage: '执行截图失败',
        })
    }

    /**
     * 关闭会话并读取录像路径
     *
     * @param {object|null} session 浏览器会话
     * @param {object} fields 日志字段
     * @returns {Promise<string|null>} 录像路径
     */
    async function closeAndGetVideoPath(session, fields) {
        if (!session) {
            return null
        }
        try {
            await session.close()
        } catch (error) {
            log.warn('会话关闭失败', {
                ...fields,
                reason: toErrorText(error),
            })
        }
        if (typeof session.videoPath !== 'function') {
            return null
        }
        try {
            return await session.videoPath()
        } catch (error) {
            log.warn('读取录像失败', {
                ...fields,
                reason: toErrorText(error),
            })
            return null
        }
    }

    /**
     * 截图、关闭会话并上传产物
     *
     * @param {object} params 收尾参数
     * @param {object|null} params.session 浏览器会话
     * @param {object} params.fields 日志字段
     * @param {number|null} params.executionId 执行记录 ID
     * @returns {Promise<{screenshotUrl: string|null, videoUrl: string|null}>} 产物地址
     */
    async function finalize({session, fields, executionId}) {
        const screenshotBuffer = await captureEndScreenshot(
            session?.page,
            fields,
        )
        const videoPath = await closeAndGetVideoPath(session, fields)
        return await upload(executionId, screenshotBuffer, videoPath)
    }

    return {finalize}
}
