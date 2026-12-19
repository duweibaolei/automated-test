/**
 * MQ 离线待发队列
 * 只保存断线时需要补发的结果消息，按入队顺序补发；启用文件路径时先落盘再返回，
 * 保证进程被强杀后仍可在重启时重放，不做跨节点共享
 *
 * @Author ByDWL
 */

import fs from 'node:fs'
import path from 'node:path'

import {BUFFER_ENCODING, DEFAULT_OUTBOX_MAX_ENTRIES} from '../../constants/index.js'

/**
 * 从磁盘读取待发消息
 *
 * @param {string|null} filePath 持久化文件路径
 * @param {object} log 日志器
 * @returns {Array<{routingKey: string, payload: object}>} 待发消息
 */
function loadMessages(filePath, log) {
    if (!filePath || !fs.existsSync(filePath)) {
        return []
    }
    try {
        const raw = fs.readFileSync(filePath, BUFFER_ENCODING.UTF8)
        const parsed = JSON.parse(raw)
        if (!Array.isArray(parsed)) {
            throw new Error('待发文件内容不是数组')
        }
        return parsed.filter(
            (item) =>
                item &&
                typeof item.routingKey === 'string' &&
                item.payload !== undefined,
        )
    } catch (error) {
        log.error('待发队列文件读取失败，按空队列启动', {
            filePath,
            reason: error.message,
        })
        return []
    }
}

/**
 * 创建待发队列
 *
 * @param {object} params 依赖
 * @param {object} params.log 日志器
 * @param {Function} params.publish 实际发布函数
 * @param {Function} params.isReady 发布通道是否可用
 * @param {string|null} [params.filePath] 持久化文件路径，为空时仅内存保存
 * @param {number} [params.maxEntries] 待发消息上限
 * @returns {object} 待发队列
 */
export function createOutbox({
                                 log,
                                 publish,
                                 isReady,
                                 filePath = null,
                                 maxEntries = DEFAULT_OUTBOX_MAX_ENTRIES,
                             }) {
    const limit = Math.max(1, maxEntries)
    /** @type {Array<{routingKey: string, payload: object}>} */
    const messages = loadMessages(filePath, log)

    /**
     * 把当前队列整体写入磁盘
     * 先写临时文件再重命名，避免进程中断留下半截文件
     */
    function persist() {
        if (!filePath) {
            return
        }
        try {
            fs.mkdirSync(path.dirname(filePath), {recursive: true})
            const temporary = `${filePath}.tmp`
            fs.writeFileSync(temporary, JSON.stringify(messages), BUFFER_ENCODING.UTF8)
            fs.renameSync(temporary, filePath)
        } catch (error) {
            log.error('待发队列落盘失败，结果可能丢失', {
                filePath,
                pending: messages.length,
                reason: error.message,
            })
        }
    }

    /**
     * 加入一条待发消息
     * 落盘完成后再返回，调用方可以在收到发布确认前销毁内存状态
     *
     * @param {string} routingKey 路由键
     * @param {object} payload 消息负载
     */
    function enqueue(routingKey, payload) {
        if (messages.length >= limit) {
            const dropped = messages.shift()
            log.error('待发队列已满，丢弃最早一条消息', {
                maxEntries: limit,
                droppedExecutionId: dropped?.payload?.executionId ?? null,
            })
        }
        messages.push({routingKey, payload})
        persist()
        log.warn('MQ 未连接，消息进入待发队列', {
            routingKey,
            pending: messages.length,
        })
    }

    /**
     * 按顺序补发待发消息
     * 发布失败时保留队首消息，成功收到发布确认后才移除
     *
     * @returns {Promise<void>} 完成信号
     */
    async function flush() {
        while (messages.length && isReady()) {
            const pending = messages[0]
            await publish(pending.routingKey, pending.payload)
            messages.shift()
            persist()
        }
    }

    return {
        enqueue,
        flush,
        get pending() {
            return messages.length
        },
        get filePath() {
            return filePath
        },
    }
}
