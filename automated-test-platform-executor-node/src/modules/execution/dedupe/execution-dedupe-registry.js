/**
 * 执行指令幂等登记表
 * 按 executionId 维护受理状态：processing 表示已受理且未完成，result-queued 表示结果已进入待发队列等待补发，
 * done 表示结果已投递完成；done 与 result-queued 的重复投递直接跳过，本进程 processing 的重复投递也跳过避免并发双跑
 *
 * @Author ByDWL
 */

import {
    EXECUTION_DEDUPE_MAX_ENTRIES,
    EXECUTION_DEDUPE_MAX_RETRY,
    EXECUTION_DEDUPE_TTL_MS,
} from '../../../constants/index.js'

// 登记状态：已受理未完成、结果待补发、已完成
const DEDUPE_STATE = Object.freeze({
    PROCESSING: 'processing',
    RESULT_QUEUED: 'result-queued',
    DONE: 'done',
})

// 跳过执行的原因，供日志区分重复投递与不可重跑
export const DEDUPE_SKIP_REASON = Object.freeze({
    DONE: 'done',
    RESULT_QUEUED: 'result-queued',
    IN_FLIGHT: 'in-flight',
    NON_RETRYABLE: 'non-retryable',
    RETRY_EXHAUSTED: 'retry-exhausted',
})

// 允许执行的原因，重跑原因写入 retryReason 供排查
export const DEDUPE_RUN_REASON = Object.freeze({
    FIRST: 'first',
    REDELIVERY: 'redelivery',
    RETRYABLE_RETRY: 'retryable-retry',
})

// 本进程崩溃与跨进程重投在本地没有登记时的重跑原因
export const DEDUPE_UNKNOWN_RETRY_REASON = 'cross-process-unknown'

/**
 * 创建执行指令幂等登记表
 *
 * @param {object} [options] 选项
 * @param {number} [options.ttlMs] 幂等窗口
 * @param {number} [options.maxEntries] 最大登记条数
 * @param {number} [options.maxRetry] 可重试失败允许的重跑次数
 * @param {Function} [options.now] 当前时间函数，测试可注入
 * @returns {object} 幂等登记表
 */
export function createExecutionDedupeRegistry({
                                                  ttlMs = EXECUTION_DEDUPE_TTL_MS,
                                                  maxEntries = EXECUTION_DEDUPE_MAX_ENTRIES,
                                                  maxRetry = EXECUTION_DEDUPE_MAX_RETRY,
                                                  now = Date.now,
                                              } = {}) {
    const seen = new Map()

    /**
     * 清理超出窗口与超量的登记
     *
     * @param {number} current 当前时间
     */
    function sweep(current) {
        for (const [key, entry] of seen) {
            if (current - entry.seenAt <= ttlMs) {
                break
            }
            seen.delete(key)
        }
        while (seen.size >= maxEntries) {
            seen.delete(seen.keys().next().value)
        }
    }

    /**
     * 登记一次执行指令
     * <p>
     * 无登记视为首次受理或跨进程重投，允许执行；processing 且本进程仍在执行时跳过，
     * 只有上一次失败被标记为可重试才允许在重跑次数内再次执行
     *
     * @param {number|string} executionId 执行记录 ID
     * @param {object} [options] 选项
     * @param {boolean} [options.redelivered] 是否为 broker 重投消息
     * @returns {{run: boolean, reason: string, retryReason: string|null}} 执行裁决
     */
    function begin(executionId, {redelivered = false} = {}) {
        const key = String(executionId)
        const current = now()
        sweep(current)
        const entry = seen.get(key)
        if (entry) {
            if (entry.state === DEDUPE_STATE.DONE) {
                return {run: false, reason: DEDUPE_SKIP_REASON.DONE, retryReason: null}
            }
            if (entry.state === DEDUPE_STATE.RESULT_QUEUED) {
                return {run: false, reason: DEDUPE_SKIP_REASON.RESULT_QUEUED, retryReason: null}
            }
            if (entry.active) {
                return {run: false, reason: DEDUPE_SKIP_REASON.IN_FLIGHT, retryReason: null}
            }
            if (!entry.retryable) {
                return {run: false, reason: DEDUPE_SKIP_REASON.NON_RETRYABLE, retryReason: null}
            }
            if (entry.attempts >= maxRetry) {
                return {run: false, reason: DEDUPE_SKIP_REASON.RETRY_EXHAUSTED, retryReason: null}
            }
            entry.active = true
            entry.attempts += 1
            entry.seenAt = current
            return {
                run: true,
                reason: DEDUPE_RUN_REASON.RETRYABLE_RETRY,
                retryReason: entry.failureReason ?? DEDUPE_UNKNOWN_RETRY_REASON,
            }
        }
        seen.set(key, {
            state: DEDUPE_STATE.PROCESSING,
            active: true,
            retryable: false,
            failureReason: null,
            attempts: 0,
            seenAt: current,
        })
        return {
            run: true,
            reason: redelivered ? DEDUPE_RUN_REASON.REDELIVERY : DEDUPE_RUN_REASON.FIRST,
            retryReason: redelivered ? DEDUPE_UNKNOWN_RETRY_REASON : null,
        }
    }

    /**
     * 标记结果已投递完成
     * <p>
     * 必须在 ACK 之前调用：完成后重投只 ACK 不再执行
     *
     * @param {number|string} executionId 执行记录 ID
     */
    function markDone(executionId) {
        const key = String(executionId)
        const entry = seen.get(key)
        if (!entry) {
            return
        }
        entry.state = DEDUPE_STATE.DONE
        entry.active = false
        entry.retryable = false
        entry.failureReason = null
        entry.seenAt = now()
    }

    /**
     * 标记结果已进入待发队列等待补发
     * <p>
     * 执行本身已经完成，禁止因 broker 重投再次执行；重连时 broker 先补发待发结果再恢复消费，
     * 因此后续重投命中该状态即可直接确认原指令
     *
     * @param {number|string} executionId 执行记录 ID
     */
    function markResultQueued(executionId) {
        const key = String(executionId)
        const entry = seen.get(key)
        if (!entry) {
            return
        }
        entry.state = DEDUPE_STATE.RESULT_QUEUED
        entry.active = false
        entry.retryable = false
        entry.failureReason = null
        entry.seenAt = now()
    }

    /**
     * 标记本次执行失败
     * <p>
     * 可重试失败保留 processing 并在重跑次数内允许再次执行；不可重试失败不再重跑，
     * 后续重复投递按 non-retryable 跳过
     *
     * @param {number|string} executionId 执行记录 ID
     * @param {object} options 选项
     * @param {boolean} options.retryable 是否允许重跑
     * @param {string} options.reason 失败原因，重跑时作为 retryReason 输出
     */
    function markFailed(executionId, {retryable, reason}) {
        const key = String(executionId)
        const entry = seen.get(key)
        if (!entry) {
            return
        }
        entry.active = false
        entry.retryable = retryable === true
        entry.failureReason = reason ?? null
        entry.seenAt = now()
    }

    return {
        begin,
        markDone,
        markResultQueued,
        markFailed,
        get size() {
            return seen.size
        },
    }
}
