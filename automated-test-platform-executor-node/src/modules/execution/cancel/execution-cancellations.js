/**
 * 执行取消登记表
 * 记录按 executionId 的取消状态，供执行编排在步骤间检查并在取消时关闭浏览器会话；
 * 取消可能先于执行开始到达，因此未登记的执行也会保留短期取消标记
 *
 * @Author ByDWL
 */

import {CANCEL_PENDING_MAX_ENTRIES, DEFAULT_CANCEL_PENDING_TTL_MS,} from '../../../constants/index.js'

/**
 * 创建执行取消登记表
 *
 * @param {object} params 依赖
 * @param {object} params.log 日志器
 * @param {number} [params.pendingTtlMs] 未开始执行的取消标记保留时长
 * @param {number} [params.maxEntries] 登记项上限，超出时清理最早的未跟踪项
 * @returns {object} 取消登记表
 */
export function createExecutionCancellations({
                                                 log,
                                                 pendingTtlMs = DEFAULT_CANCEL_PENDING_TTL_MS,
                                                 maxEntries = CANCEL_PENDING_MAX_ENTRIES,
                                             } = {}) {
    /** @type {Map<string, {cancelled: boolean, tracked: boolean, createdAt: number, handlers: Set<Function>}>} */
    const entries = new Map()

    /**
     * 清理超时未跟踪的取消标记，避免未知 executionId 长期占用内存
     */
    function sweep() {
        const now = Date.now()
        for (const [key, entry] of entries) {
            if (!entry.tracked && now - entry.createdAt >= pendingTtlMs) {
                entries.delete(key)
            }
        }
        while (entries.size > maxEntries) {
            const removable = [...entries.entries()].find(
                ([, entry]) => !entry.tracked,
            )
            if (!removable) {
                break
            }
            entries.delete(removable[0])
        }
    }

    /**
     * 读取或创建登记项
     *
     * @param {number|string} executionId 执行记录 ID
     * @returns {object} 登记项
     */
    function ensure(executionId) {
        const key = String(executionId)
        let entry = entries.get(key)
        if (!entry) {
            entry = {
                cancelled: false,
                tracked: false,
                createdAt: Date.now(),
                handlers: new Set(),
            }
            entries.set(key, entry)
        }
        return entry
    }

    /**
     * 跟踪一次执行
     *
     * @param {number|string} executionId 执行记录 ID
     * @returns {object} 跟踪句柄
     */
    function track(executionId) {
        sweep()
        const key = String(executionId)
        const entry = ensure(executionId)
        entry.tracked = true
        return {
            /**
             * 当前是否已取消
             *
             * @returns {boolean} 已取消返回 true
             */
            isCancelled() {
                return entry.cancelled
            },
            /**
             * 订阅取消事件
             *
             * @param {Function} handler 取消回调
             * @returns {Function} 取消订阅函数
             */
            subscribe(handler) {
                entry.handlers.add(handler)
                return () => entry.handlers.delete(handler)
            },
            /**
             * 结束跟踪并保留取消标记到 TTL 到期，避免结果收尾期间重复取消产生歧义
             */
            release() {
                entry.handlers.clear()
                entry.tracked = false
                entry.createdAt = Date.now()
            },
        }
    }

    /**
     * 请求取消一次执行
     *
     * @param {number|string} executionId 执行记录 ID
     * @returns {boolean} 是否有已跟踪的执行收到取消
     */
    function requestCancel(executionId) {
        sweep()
        const entry = ensure(executionId)
        if (entry.cancelled) {
            return entry.tracked
        }
        entry.cancelled = true
        for (const handler of [...entry.handlers]) {
            try {
                handler()
            } catch (error) {
                log?.warn('取消回调执行异常', {
                    executionId,
                    reason: String(error),
                })
            }
        }
        return entry.tracked
    }

    return {
        track,
        requestCancel,
        get pending() {
            return entries.size
        },
    }
}
