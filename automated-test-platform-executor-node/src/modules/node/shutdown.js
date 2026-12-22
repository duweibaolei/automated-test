/**
 * 优雅关闭
 * 依次停止入口接收、等待在跑用例、释放浏览器与 MQ；drain 与收尾使用独立预算，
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
 * @param {object} params.runtime 运行时调度器，提供 stopIntake/drain/finalize
 * @returns {object} 关闭控制器
 */
export function createShutdownController({config, log, runtime}) {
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
        // 关闭总预算兜底：drain 自身有超时，这里防止停止入口与排空阶段卡死
        const overallTimer = startForceTimer(
            drainBudgetMs + finalizeBudgetMs,
            'drain',
        )

        const stopStartedAt = Date.now()
        await runtime.stopIntake()

        const drainStartedAt = Date.now()
        const drained = await runtime.drain(drainBudgetMs)
        if (!drained) {
            log.warn('仍有执行中的用例未结束', {
                drainMs: Date.now() - drainStartedAt,
            })
        }

        // drain 结束即切换为收尾预算，浏览器关闭与待发补发不再与 drain 争抢时间
        clearTimeout(overallTimer)
        const finalizeTimer = startForceTimer(finalizeBudgetMs, 'finalize')
        const finalizeStartedAt = Date.now()
        await runtime.finalize()
        clearTimeout(finalizeTimer)

        log.info('优雅关闭完成', {
            stopIntakeMs: drainStartedAt - stopStartedAt,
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
