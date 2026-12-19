/**
 * 优雅关闭
 * 依次停止消费、等待在跑用例、关闭浏览器与 MQ；drain 与收尾使用独立预算，
 * 超时后强制退出，避免收尾阶段来不及执行
 *
 * @Author ByDWL
 */

import {SHUTDOWN_SIGNALS} from '../../constants/index.js'

/**
 * 创建关闭控制器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object} params.broker RabbitMQ 客户端
 * @param {object} params.browserManager 浏览器管理器
 * @param {object} params.semaphore 并发信号量
 * @param {object} params.heartbeat 心跳上报器
 * @returns {object} 关闭控制器
 */
export function createShutdownController({
                                             config,
                                             log,
                                             broker,
                                             browserManager,
                                             semaphore,
                                             heartbeat,
                                         }) {
    let shuttingDown = false
    /** @type {Function|null} */
    let exitHook = null

    /**
     * 创建强制退出定时器
     *
     * @param {number} timeoutMs 超时时间
     * @param {string} stage 阶段名
     * @returns {object} 定时器
     */
    function startForceTimer(timeoutMs, stage) {
        const timer = setTimeout(() => {
            log.error('优雅关闭超时，强制退出', {stage, timeoutMs})
            if (exitHook) {
                exitHook(1)
            } else {
                process.exit(1)
            }
        }, timeoutMs)
        timer.unref?.()
        return timer
    }

    /**
     * 执行关闭流程
     *
     * @param {string} signal 信号名
     * @returns {Promise<void>} 完成信号
     */
    async function shutdown(signal) {
        if (shuttingDown) {
            log.warn('关闭流程已在进行', {signal})
            return
        }
        shuttingDown = true
        log.info('收到停止信号，开始优雅关闭', {signal})

        const drainBudgetMs = config.node.shutdownTimeoutMs
        const finalizeBudgetMs =
            config.node.shutdownFinalizeTimeoutMs ?? drainBudgetMs
        // drain 阶段兜底：drain 自身有超时，这里防止 stopConsume 卡死
        const overallTimer = startForceTimer(
            drainBudgetMs + finalizeBudgetMs,
            'drain',
        )

        heartbeat.stop()
        const stopStartedAt = Date.now()
        await broker.stopConsume()

        const drainStartedAt = Date.now()
        const drained = await semaphore.drain(drainBudgetMs)
        if (!drained) {
            log.warn('仍有执行中的用例未结束', {
                inFlight: semaphore.inFlight,
                drainMs: Date.now() - drainStartedAt,
            })
        }

        // drain 结束即切换为收尾预算，浏览器关闭与待发补发不再与 drain 争抢时间
        clearTimeout(overallTimer)
        const finalizeTimer = startForceTimer(finalizeBudgetMs, 'finalize')
        const finalizeStartedAt = Date.now()
        await browserManager.closeAll()
        await broker.close()
        clearTimeout(finalizeTimer)

        log.info('优雅关闭完成', {
            stopConsumeMs: drainStartedAt - stopStartedAt,
            drainMs: finalizeStartedAt - drainStartedAt,
            finalizeMs: Date.now() - finalizeStartedAt,
            drainBudgetMs,
            finalizeBudgetMs,
        })
        if (exitHook) {
            exitHook(0)
        }
    }

    /**
     * 注册进程信号
     *
     * @param {Function} [onExit] 退出回调
     */
    function register(onExit) {
        exitHook = onExit ?? ((code) => process.exit(code))
        for (const signal of SHUTDOWN_SIGNALS) {
            process.on(signal, () => {
                shutdown(signal).catch((error) => {
                    log.error('关闭流程异常', {reason: String(error)})
                    exitHook(1)
                })
            })
        }
    }

    return {register, shutdown}
}
