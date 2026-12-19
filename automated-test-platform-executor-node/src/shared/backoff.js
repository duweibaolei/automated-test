/**
 * 重连退避计算
 * 按失败次数生成指数退避并叠加抖动，超过上限后固定在上限，避免稳定的重连风暴
 *
 * @Author ByDWL
 */

/**
 * 计算下一次重连等待时间
 *
 * @param {object} params 参数
 * @param {number} params.attempt 已失败次数（从 0 开始）
 * @param {number} params.baseMs 基础间隔
 * @param {number} params.maxMs 最大间隔
 * @param {number} [params.jitterRatio] 抖动比例，0 表示无抖动
 * @param {Function} [params.random] 随机数生成器，便于测试
 * @returns {number} 等待毫秒数
 */
export function computeBackoffDelay({
                                        attempt,
                                        baseMs,
                                        maxMs,
                                        jitterRatio = 0,
                                        random = Math.random,
                                    }) {
    const safeBase = Math.max(1, baseMs)
    const safeMax = Math.max(safeBase, maxMs)
    const exponential = Math.min(
        safeMax,
        safeBase * 2 ** Math.max(0, attempt),
    )
    const jitter = exponential * jitterRatio * (random() * 2 - 1)
    return Math.max(safeBase, Math.min(safeMax, Math.round(exponential + jitter)))
}
