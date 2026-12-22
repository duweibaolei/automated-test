/**
 * 执行浏览器会话控制
 * 统一打开执行会话、绑定取消中断与执行总时长定时器，并在结束时释放定时器与订阅
 *
 * @Author ByDWL
 */

import path from 'node:path'

import {toErrorReason} from '../../../shared/error-message.js'

/**
 * 创建执行会话控制器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @returns {object} 会话控制器
 */
export function createExecutionSessionManager({config, log}) {
    const executionTimeoutMs = config.node?.executionTimeoutMs ?? 0

    /**
     * 打开一次执行会话并绑定取消与超时中断
     *
     * @param {object} params 会话参数
     * @param {object} params.browserManager 浏览器管理器
     * @param {object} params.message 执行指令
     * @param {number|null} params.executionId 执行记录 ID
     * @param {object|null} params.cancellation 取消跟踪句柄
     * @param {Date} params.startedAt 开始时间
     * @returns {Promise<object>} 会话控制句柄
     */
    async function open({
                            browserManager,
                            message,
                            executionId,
                            cancellation,
                            startedAt,
                        }) {
        let session = null
        let unsubscribeCancel = null
        let timeoutTimer = null
        let timedOut = false
        const deadline =
            executionTimeoutMs > 0
                ? startedAt.getTime() + executionTimeoutMs
                : null

        session = await browserManager.openSession({
            browserType: message?.browserType || config.browser.type,
            recordVideo: config.video?.enabled === true,
            // 录像目录按执行隔离，上传成功后由上传器删除本地文件
            videoDir: config.video?.dir
                ? path.join(config.video.dir, String(executionId))
                : null,
        })
        // 取消时直接关闭会话以中断正在执行的步骤，后续按取消结果收尾
        if (cancellation) {
            unsubscribeCancel = cancellation.subscribe(() => {
                session?.close().catch((error) => {
                    log.warn('取消时关闭浏览器会话失败', {
                        executionId,
                        reason: toErrorReason(error),
                    })
                })
            })
        }
        // 用例总时长兜底：到时关闭会话中断卡住的步骤，步骤间不再继续
        if (deadline !== null) {
            timeoutTimer = setTimeout(() => {
                timedOut = true
                log.warn('执行超时，关闭浏览器会话中断当前步骤', {
                    executionId,
                    executionTimeoutMs,
                })
                session?.close().catch((error) => {
                    log.warn('执行超时关闭浏览器会话失败', {
                        executionId,
                        reason: toErrorReason(error),
                    })
                })
            }, Math.max(0, deadline - Date.now()))
            timeoutTimer.unref?.()
        }

        /**
         * 清理定时器并取消事件订阅
         */
        function dispose() {
            if (timeoutTimer) {
                clearTimeout(timeoutTimer)
                timeoutTimer = null
            }
            unsubscribeCancel?.()
            unsubscribeCancel = null
        }

        return {
            session,
            deadline,
            executionTimeoutMs,
            isTimedOut: () => timedOut,
            dispose,
        }
    }

    return {open}
}
