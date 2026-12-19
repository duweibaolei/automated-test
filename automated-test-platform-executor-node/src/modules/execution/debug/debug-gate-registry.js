/**
 * 调试闸门注册表
 * 每个调试会话最多保留一个闸门，控制指令按 sessionId 精确投递
 *
 * @Author ByDWL
 */

import {DEFAULT_DEBUG_GATE_TIMEOUT_MS} from '../../../constants/index.js'
import {createDebugGate} from './debug-gate.js'

/**
 * 创建调试闸门注册表
 *
 * @param {object} [options] 选项
 * @param {number} [options.timeoutMs] 等待超时
 * @returns {object} 注册表
 */
export function createDebugGateRegistry({
                                            timeoutMs = DEFAULT_DEBUG_GATE_TIMEOUT_MS,
                                        } = {}) {
    /** @type {Map<string, object>} */
    const gates = new Map()

    /**
     * 注册或复用会话闸门
     *
     * @param {number|string} sessionId 会话 ID
     * @returns {object} 闸门
     */
    function register(sessionId) {
        const key = String(sessionId)
        let gate = gates.get(key)
        if (!gate) {
            gate = createDebugGate({timeoutMs})
            gates.set(key, gate)
        }
        return gate
    }

    /**
     * 查找会话闸门
     *
     * @param {number|string} sessionId 会话 ID
     * @returns {object|null} 闸门
     */
    function find(sessionId) {
        return gates.get(String(sessionId)) ?? null
    }

    /**
     * 向会话闸门投递指令
     *
     * @param {number|string} sessionId 会话 ID
     * @param {string} command 指令
     * @returns {boolean} 是否受理
     */
    function deliver(sessionId, command) {
        const gate = find(sessionId)
        return gate ? gate.resolve(command) : false
    }

    /**
     * 释放会话闸门
     *
     * @param {number|string} sessionId 会话 ID
     */
    function release(sessionId) {
        gates.delete(String(sessionId))
    }

    return {
        register,
        find,
        deliver,
        release,
        get size() {
            return gates.size
        },
    }
}
