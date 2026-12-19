/**
 * 单步调试闸门
 * 每执行完一步暂停并等待 NEXT/CONTINUE/STOP，超时以 EXPIRED 拒绝
 *
 * @Author ByDWL
 */

import {DEBUG_COMMAND, DEBUG_EVENT, DEFAULT_DEBUG_GATE_TIMEOUT_MS,} from '../../../constants/index.js'

/**
 * 判断是否为合法调试控制指令
 *
 * @param {unknown} command 指令
 * @returns {boolean} 是否合法
 */
export function isDebugCommand(command) {
    return (
        typeof command === 'string' &&
        Object.values(DEBUG_COMMAND).includes(command)
    )
}

/**
 * 创建调试闸门
 *
 * @param {object} [options] 选项
 * @param {number} [options.timeoutMs] 等待超时
 * @returns {object} 闸门
 */
export function createDebugGate({
                                    timeoutMs = DEFAULT_DEBUG_GATE_TIMEOUT_MS,
                                } = {}) {
    let waiting = false
    let queuedCommand = null
    let timer = null
    let settleResolve = null

    /**
     * 清理等待状态
     */
    function cleanup() {
        waiting = false
        if (timer) {
            clearTimeout(timer)
            timer = null
        }
    }

    /**
     * 等待控制指令
     *
     * @param {number} [timeout] 超时毫秒
     * @returns {Promise<string>} 控制指令
     */
    function waitForCommand(timeout = timeoutMs) {
        if (queuedCommand) {
            const command = queuedCommand
            queuedCommand = null
            return Promise.resolve(command)
        }
        if (waiting) {
            return Promise.reject(new Error('调试闸门已在等待中'))
        }
        waiting = true
        return new Promise((resolve, reject) => {
            settleResolve = resolve
            timer = setTimeout(
                () => {
                    if (!waiting) {
                        return
                    }
                    cleanup()
                    settleResolve = null
                    const error = new Error('等待调试控制指令超时')
                    error.code = DEBUG_EVENT.EXPIRED
                    reject(error)
                },
                Math.max(0, Number(timeout) || 0),
            )
            timer.unref?.()
        })
    }

    /**
     * 开始一次等待
     *
     * @returns {Promise<string>} 控制指令
     */
    function begin() {
        return waitForCommand(timeoutMs)
    }

    /**
     * 投递控制指令
     * 尚未开始等待时暂存最新指令，下次等待立即消费
     *
     * @param {string} command 指令
     * @returns {boolean} 是否受理
     */
    function resolve(command) {
        if (!isDebugCommand(command)) {
            return false
        }
        if (!waiting || !settleResolve) {
            queuedCommand = command
            return true
        }
        const release = settleResolve
        cleanup()
        settleResolve = null
        release(command)
        return true
    }

    return {
        begin,
        waitForCommand,
        resolve,
        get pending() {
            return waiting
        },
        get command() {
            return queuedCommand
        },
    }
}
