/**
 * 执行产物上传器
 * 截图与录像通过节点上传接口落盘并返回可访问地址，上传失败只告警，不阻断结果回传
 *
 * @Author ByDWL
 */

import {readFile, unlink} from 'node:fs/promises'
import path from 'node:path'

import {
    ARTIFACT_UPLOAD_PATH,
    DEFAULT_ARTIFACT_FILE_EXTENSION,
    DEFAULT_ARTIFACT_TIMEOUT_MS,
    DEFAULT_OCTET_STREAM_CONTENT_TYPE,
    NODE_TOKEN_HEADER,
} from '../../../constants/index.js'

/** 扩展名到内容类型的映射 */
const CONTENT_TYPES = Object.freeze({
    png: 'image/png',
    jpg: 'image/jpeg',
    jpeg: 'image/jpeg',
    webp: 'image/webp',
    mp4: 'video/mp4',
    webm: 'video/webm',
})

/**
 * 按文件名推导内容类型
 *
 * @param {string} fileName 文件名
 * @returns {string} 内容类型
 */
function contentTypeOf(fileName) {
    const extension = path
        .extname(String(fileName ?? ''))
        .replace('.', '')
        .toLowerCase()
    return CONTENT_TYPES[extension] ?? DEFAULT_OCTET_STREAM_CONTENT_TYPE
}

/**
 * 创建产物上传器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @returns {object} 上传器
 */
export function createArtifactUploader({config, log}) {
    const settings = config.artifact ?? {}

    /**
     * 上传一个产物
     *
     * @param {object} artifact 产物
     * @param {number} artifact.executionId 执行记录 ID
     * @param {string} artifact.kind 产物类型
     * @param {string} [artifact.filePath] 本地文件路径
     * @param {Buffer} [artifact.buffer] 内存内容
     * @param {string} [artifact.fileName] 上传文件名
     * @returns {Promise<string|null>} 可访问地址，失败返回 null
     */
    async function upload({
                              executionId,
                              kind,
                              filePath = null,
                              buffer = null,
                              fileName = null,
                          }) {
        if (!settings.enabled || !executionId) {
            return null
        }
        try {
            const content =
                buffer ?? (filePath ? await readFile(filePath) : null)
            if (!content || content.length === 0) {
                return null
            }
            const name =
                fileName ??
                (filePath
                    ? path.basename(filePath)
                    : `${kind}.${DEFAULT_ARTIFACT_FILE_EXTENSION}`)
            const form = new FormData()
            form.append('action', 'executionArtifact.upload')
            form.append('id', String(executionId))
            form.append('kind', kind)
            form.append(
                'file',
                new Blob([content], {type: contentTypeOf(name)}),
                name,
            )

            const baseUrl = String(settings.baseUrl ?? '').replace(/\/+$/, '')
            const response = await fetch(
                `${baseUrl}${ARTIFACT_UPLOAD_PATH}`,
                {
                    method: 'POST',
                    headers: {[NODE_TOKEN_HEADER]: settings.nodeToken},
                    body: form,
                    signal: AbortSignal.timeout(
                        settings.timeoutMs ?? DEFAULT_ARTIFACT_TIMEOUT_MS,
                    ),
                },
            )
            const payload = await response.json().catch(() => null)
            const url = payload?.data?.url ?? null
            if (!response.ok || !url) {
                throw new Error(payload?.message ?? `HTTP ${response.status}`)
            }
            log.info('执行产物已上传', {executionId, kind, url})
            // 录像等本地文件上传成功后删除，避免磁盘随执行次数线性增长
            if (filePath) {
                try {
                    await unlink(filePath)
                } catch (removeError) {
                    log.warn('执行产物本地文件删除失败，需人工清理', {
                        executionId,
                        kind,
                        filePath,
                        reason: removeError.message,
                    })
                }
            }
            return url
        } catch (error) {
            log.warn('执行产物上传失败，已忽略', {
                executionId,
                kind,
                reason: error.message,
            })
            return null
        }
    }

    return {upload}
}
