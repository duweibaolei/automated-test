/**
 * 节点统一调度入口测试
 * 验证浏览器、MQ 消费者与心跳按固定顺序启动，停止时先停心跳与订阅、排空后再关闭浏览器与连接
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createNodeScheduler} from '../../src/app/node-scheduler.js'

/**
 * 构建测试日志器
 *
 * @returns {object} 日志器
 */
function silentLogger() {
    return {
        debug() {
        },
        info() {
        },
        warn() {
        },
        error() {
        },
    }
}

/**
 * 构建调度器测试依赖
 *
 * @returns {{scheduler: object, calls: Array}} 调度器与调用序列
 */
function buildScheduler() {
    const calls = []
    const config = {
        rabbitMq: {commandQueue: 'atp.execution.command.node-1'},
        debug: {
            executionQueue: 'atp.debug.execution.node-1',
            controlQueue: 'atp.debug.control.node-1',
        },
        cancel: {queue: 'atp.execution.cancel.node-1'},
    }
    const taskConsumer = {handle: () => calls.push('handle:task')}
    const debugControlConsumer = {handle: () => calls.push('handle:control')}
    const cancelConsumer = {handle: () => calls.push('handle:cancel')}
    const scheduler = createNodeScheduler({
        config,
        log: silentLogger(),
        browserManager: {
            startIdleReclaim: () => calls.push('browser:idle-reclaim'),
            closeAll: async () => calls.push('browser:close-all'),
        },
        broker: {
            connect: async () => calls.push('broker:connect'),
            subscribe: async ({queue, label, handler}) => {
                calls.push(`subscribe:${queue}:${label}`)
                assert.equal(typeof handler, 'function')
            },
            unsubscribe: async (queue) => calls.push(`unsubscribe:${queue}`),
            close: async () => calls.push('broker:close'),
        },
        semaphore: {
            drain: async (timeoutMs) => {
                calls.push(`semaphore:drain:${timeoutMs}`)
                return true
            },
        },
        heartbeat: {
            start: () => calls.push('heartbeat:start'),
            stop: () => calls.push('heartbeat:stop'),
        },
        taskConsumer,
        debugControlConsumer,
        cancelConsumer,
    })
    return {scheduler, calls}
}

test('启动顺序：空闲回收、连接、指令订阅、心跳', async () => {
    const {scheduler, calls} = buildScheduler()

    await scheduler.start()

    assert.deepEqual(calls, [
        'browser:idle-reclaim',
        'broker:connect',
        'subscribe:atp.execution.command.node-1:执行指令',
        'subscribe:atp.debug.execution.node-1:调试执行指令',
        'subscribe:atp.debug.control.node-1:调试控制指令',
        'subscribe:atp.execution.cancel.node-1:任务取消指令',
        'heartbeat:start',
    ])
    assert.deepEqual(
        scheduler.modules().map((item) => item.name),
        [
            'browser-idle-reclaim',
            'messaging-broker',
            'task-execution-consumer',
            'debug-execution-consumer',
            'debug-control-consumer',
            'cancel-consumer',
            'heartbeat',
            'browser-manager',
        ],
    )
})

test('关闭顺序：先停心跳与订阅，再排空，最后关闭浏览器与 MQ', async () => {
    const {scheduler, calls} = buildScheduler()
    await scheduler.start()
    calls.length = 0

    await scheduler.stopIntake()
    assert.deepEqual(calls, [
        'heartbeat:stop',
        'unsubscribe:atp.execution.cancel.node-1',
        'unsubscribe:atp.debug.control.node-1',
        'unsubscribe:atp.debug.execution.node-1',
        'unsubscribe:atp.execution.command.node-1',
    ])

    calls.length = 0
    const drained = await scheduler.drain(5000)
    assert.equal(drained, true)
    assert.deepEqual(calls, ['semaphore:drain:5000'])

    calls.length = 0
    await scheduler.finalize()
    assert.deepEqual(calls, ['browser:close-all', 'broker:close'])
})

test('缺少调试与取消配置时不登记对应消费者', async () => {
    const calls = []
    const scheduler = createNodeScheduler({
        config: {
            rabbitMq: {commandQueue: 'atp.execution.command.node-1'},
        },
        log: silentLogger(),
        browserManager: {
            startIdleReclaim: () => {
            },
            closeAll: async () => {
            },
        },
        broker: {
            connect: async () => {
            },
            subscribe: async ({queue}) => calls.push(queue),
            unsubscribe: async () => {
            },
            close: async () => {
            },
        },
        semaphore: {drain: async () => true},
        heartbeat: {
            start: () => {
            }, stop: () => {
            }
        },
        taskConsumer: {
            handle: () => {
            }
        },
        debugControlConsumer: {
            handle: () => {
            }
        },
        cancelConsumer: {
            handle: () => {
            }
        },
    })

    await scheduler.start()

    assert.deepEqual(calls, ['atp.execution.command.node-1'])
})
