/**
 * 调试闸门测试
 * 覆盖调试指令、等待超时和按会话投递
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createDebugGate} from '../../../src/modules/execution/debug/debug-gate.js'
import {DEFAULT_DEBUG_GATE_TIMEOUT_MS} from '../../../src/constants/index.js'
import {createDebugGateRegistry} from '../../../src/modules/execution/debug/debug-gate-registry.js'

test('闸门默认超时为 120 秒', () => {
    assert.equal(DEFAULT_DEBUG_GATE_TIMEOUT_MS, 120000)
})

test('NEXT 指令释放等待', async () => {
    const gate = createDebugGate({timeoutMs: 50})
    const waiting = gate.begin()
    assert.equal(gate.pending, true)

    assert.equal(gate.resolve('NEXT'), true)
    assert.equal(await waiting, 'NEXT')
    assert.equal(gate.pending, false)
})

test('CONTINUE 指令释放等待', async () => {
    const gate = createDebugGate({timeoutMs: 50})
    const waiting = gate.begin()

    assert.equal(gate.resolve('CONTINUE'), true)
    assert.equal(await waiting, 'CONTINUE')
    assert.equal(gate.pending, false)
})

test('STOP 指令释放等待', async () => {
    const gate = createDebugGate({timeoutMs: 50})
    const waiting = gate.waitForCommand(50)

    assert.equal(gate.resolve('STOP'), true)
    assert.equal(await waiting, 'STOP')
    assert.equal(gate.pending, false)
})

test('等待超时以 EXPIRED 拒绝', async () => {
    const gate = createDebugGate({timeoutMs: 20})
    // 闸门计时器使用 unref，测试需自行保持事件循环存活以等待超时回调
    const keepAlive = setTimeout(() => {
    }, 100)
    try {
        await assert.rejects(gate.begin(), (error) => {
            assert.equal(error.code, 'EXPIRED')
            return true
        })
    } finally {
        clearTimeout(keepAlive)
    }
    assert.equal(gate.pending, false)
})

test('未知指令被拒绝且不释放等待', async () => {
    const gate = createDebugGate({timeoutMs: 20})
    const keepAlive = setTimeout(() => {
    }, 100)
    try {
        const waiting = gate.begin()

        assert.equal(gate.resolve('PAUSE'), false)
        await assert.rejects(waiting, (error) => error.code === 'EXPIRED')
    } finally {
        clearTimeout(keepAlive)
    }
})

test('等待开始前的指令会被暂存并在下次等待立即消费', async () => {
    const gate = createDebugGate({timeoutMs: 20})

    assert.equal(gate.resolve('NEXT'), true)
    assert.equal(await gate.waitForCommand(20), 'NEXT')
})

test('注册表按会话投递且未知会话返回 false', () => {
    const registry = createDebugGateRegistry({timeoutMs: 20})
    const gate = registry.register(101)

    assert.equal(registry.find(101), gate)
    assert.equal(registry.deliver(999, 'NEXT'), false)
    assert.equal(registry.deliver(101, 'NEXT'), true)

    registry.release(101)
    assert.equal(registry.find(101), null)
    assert.equal(registry.size, 0)
})
