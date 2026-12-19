/**
 * 并发信号量
 * 限制同时运行的用例数量，并与队列 prefetch 共同防止节点超载
 *
 * @Author ByDWL
 */

import {MIN_NODE_CONCURRENCY, SEMAPHORE_DRAIN_POLL_INTERVAL_MS,} from '../../constants/index.js'

/**
 * 创建信号量
 *
 * @param {number} limit 并发上限
 * @returns {object} 信号量
 */
export function createSemaphore(limit) {
    const max = Math.max(MIN_NODE_CONCURRENCY, limit)
    let active = 0
    /** @type {Function[]} */
    const waiters = []

    return {
        /**
         * 申请一个并发位
         *
         * @returns {Promise<void>} 获取完成
         */
        async acquire() {
            if (active < max) {
                active += 1
                return
            }
            await new Promise((resolve) => waiters.push(resolve))
        },

        /**
         * 释放一个并发位
         */
        release() {
            const next = waiters.shift()
            if (next) {
                next()
                return
            }
            active = Math.max(0, active - 1)
        },

        /**
         * 当前占用数
         *
         * @returns {number} 占用数
         */
        get inFlight() {
            return active
        },

        /**
         * 等待空闲
         *
         * @param {number} timeoutMs 超时时间
         * @returns {Promise<boolean>} 是否已空闲
         */
        async drain(timeoutMs) {
            const deadline = Date.now() + timeoutMs
            while (active > 0 && Date.now() < deadline) {
                await new Promise((resolve) => {
                    setTimeout(resolve, SEMAPHORE_DRAIN_POLL_INTERVAL_MS)
                })
            }
            return active === 0
        },
    }
}
