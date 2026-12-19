/**
 * 轻量结构化日志器
 * 统一输出级别、时间、作用域和 JSON 字段，敏感值由调用方先行脱敏；
 * 输出目标支持 stdout、文件或两者同时，文件按大小轮转为 <path>.1。
 *
 * @Author ByDWL
 */

import {appendFileSync, mkdirSync, renameSync, statSync, unlinkSync} from 'node:fs'
import {dirname} from 'node:path'

import {
    BUFFER_ENCODING,
    DEFAULT_LOG_LEVEL,
    DEFAULT_LOG_MAX_BYTES,
    DEFAULT_LOG_TARGET,
    LOG_LEVEL,
    LOG_TARGET,
} from '../constants/index.js'

const LOG_LEVEL_WEIGHTS = Object.freeze({
    [LOG_LEVEL.DEBUG]: 10,
    [LOG_LEVEL.INFO]: 20,
    [LOG_LEVEL.WARN]: 30,
    [LOG_LEVEL.ERROR]: 40,
})
const LEVEL_PAD_WIDTH = 5
const ROTATED_SUFFIX = '.1'
const FILE_ERROR_NOTICE = '日志文件写入失败，后续文件日志已停用'

/**
 * 创建日志器
 *
 * @param {string} scope 日志作用域
 * @param {string} level 最低输出级别
 * @param {object} [options] 输出选项
 * @param {string} [options.target] 输出目标：stdout/file/both
 * @param {string} [options.filePath] 文件目标路径
 * @param {number} [options.maxBytes] 单文件大小上限
 * @returns {object} 日志器
 */
export function createLogger(scope, level = DEFAULT_LOG_LEVEL, options = {}) {
    const threshold =
        LOG_LEVEL_WEIGHTS[level] ?? LOG_LEVEL_WEIGHTS[DEFAULT_LOG_LEVEL]
    const target = options.target ?? DEFAULT_LOG_TARGET
    const filePath = options.filePath
    const maxBytes =
        Number.isFinite(options.maxBytes) && options.maxBytes > 0
            ? options.maxBytes
            : DEFAULT_LOG_MAX_BYTES
    const consoleEnabled = target === LOG_TARGET.STDOUT || target === LOG_TARGET.BOTH
    const fileEnabled =
        (target === LOG_TARGET.FILE || target === LOG_TARGET.BOTH) &&
        Boolean(filePath)
    let dirReady = false
    let fileBroken = false
    // 累计错误条数，供心跳负载透出节点健康状况
    let errorCount = 0

    /**
     * 确保日志目录存在
     */
    function ensureDir() {
        if (dirReady) {
            return
        }
        mkdirSync(dirname(filePath), {recursive: true})
        dirReady = true
    }

    /**
     * 按大小轮转日志文件
     *
     * @param {number} incoming 即将写入的字节数
     */
    function rotateIfNeeded(incoming) {
        let size = 0
        try {
            size = statSync(filePath).size
        } catch {
            size = 0
        }
        if (size + incoming <= maxBytes) {
            return
        }
        try {
            unlinkSync(`${filePath}${ROTATED_SUFFIX}`)
        } catch {
            // 旧轮转文件不存在时无需处理
        }
        try {
            renameSync(filePath, `${filePath}${ROTATED_SUFFIX}`)
        } catch {
            // 当前文件不存在时无需轮转
        }
    }

    /**
     * 写入文件目标
     *
     * @param {string} line 完整日志行
     */
    function writeFile(line) {
        if (!fileEnabled || fileBroken) {
            return
        }
        const content = `${line}\n`
        try {
            ensureDir()
            rotateIfNeeded(Buffer.byteLength(content))
            appendFileSync(filePath, content, BUFFER_ENCODING.UTF8)
        } catch (error) {
            fileBroken = true
            console.error(
                `${new Date().toISOString()} ERROR [logger] ${FILE_ERROR_NOTICE}`,
                {filePath, reason: String(error)},
            )
        }
    }

    /**
     * 输出单条日志
     *
     * @param {string} name 级别名
     * @param {string} message 日志正文
     * @param {object} [fields] 结构化字段
     */
    function emit(name, message, fields) {
        if (name === LOG_LEVEL.ERROR) {
            errorCount += 1
        }
        if (LOG_LEVEL_WEIGHTS[name] < threshold) {
            return
        }
        const payload =
            fields && Object.keys(fields).length
                ? ` ${JSON.stringify(fields)}`
                : ''
        const levelText = name.toUpperCase().padEnd(LEVEL_PAD_WIDTH)
        const line = `${new Date().toISOString()} ${levelText} [${scope}] ${message}${payload}`
        if (consoleEnabled) {
            if (name === LOG_LEVEL.ERROR) {
                console.error(line)
            } else if (name === LOG_LEVEL.WARN) {
                console.warn(line)
            } else {
                console.log(line)
            }
        }
        writeFile(line)
    }

    return {
        [LOG_LEVEL.DEBUG]: (message, fields) =>
            emit(LOG_LEVEL.DEBUG, message, fields),
        [LOG_LEVEL.INFO]: (message, fields) =>
            emit(LOG_LEVEL.INFO, message, fields),
        [LOG_LEVEL.WARN]: (message, fields) =>
            emit(LOG_LEVEL.WARN, message, fields),
        [LOG_LEVEL.ERROR]: (message, fields) =>
            emit(LOG_LEVEL.ERROR, message, fields),
        get errorCount() {
            return errorCount
        },
    }
}
