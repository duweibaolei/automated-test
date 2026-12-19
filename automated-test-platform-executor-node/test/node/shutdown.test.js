/**
 * 优雅关闭测试
 * 验证 drain 与收尾使用独立预算, 收尾阶段一定执行浏览器关闭与待发补发
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createShutdownController} from '../../src/modules/node/shutdown.js'

/**
 * 构建日志器
 *
 * @param {string[]} stages 阶段记录
 * @returns {object} 日志器
 */
function buildLog(stages) {
    return {
        debug() {
        },
        info(message) {
            stages.push(message)
        },
        warn() {
        },
        error(message) {
            stages.push(`错误:${message}`)
        },
    }
}

/**
 * 构建关闭依赖
 *
 * @param {object} options 选项
 * @param {number} options.drainMs 在跑用例结束耗时
 * @param {number} options.drainTimeoutMs drain 预算
 * @param {number} options.finalizeTimeoutMs 收尾预算
 * @returns {{controller: object, calls: object, stages: string[]}} 控制器与调用记录
 */
function buildController({
                             drainMs = 0,
                             drainTimeoutMs = 50,
                             finalizeTimeoutMs = 200,
                         }) {
    const stages = []
    const calls = {stopped: 0, drained: 0, closedBrowsers: 0, closedBroker: 0, exitCodes: []}
    const controller = createShutdownController({
        config: {
            node: {
                shutdownTimeoutMs: drainTimeoutMs,
                shutdownFinalizeTimeoutMs: finalizeTimeoutMs,
            },
        },
        log: buildLog(stages),
        broker: {
            async stopConsume() {
                calls.stopped += 1
            },
            async close() {
                calls.closedBroker += 1
                stages.push('关闭 MQ')
            },
        },
        browserManager: {
            async closeAll() {
                calls.closedBrowsers += 1
                stages.push('关闭浏览器')
            },
        },
        semaphore: {
            inFlight: 1,
            async drain() {
                calls.drained += 1
                await new Promise((resolve) => setTimeout(resolve, drainMs))
                return drainMs === 0
            },
        },
        heartbeat: {
            stop() {
            }
        },
    })
    controller.register((code) => {
        calls.exitCodes.push(code)
    })
    return {controller, calls, stages}
}

test('正常关闭: 依次停止消费、drain、关闭浏览器与 MQ', async () => {
    const {controller, calls, stages} = buildController({drainMs: 0})

    await controller.shutdown('SIGTERM')

    assert.equal(calls.stopped, 1)
    assert.equal(calls.drained, 1)
    assert.equal(calls.closedBrowsers, 1)
    assert.equal(calls.closedBroker, 1)
    assert.deepEqual(calls.exitCodes, [0])
    assert.ok(stages.includes('优雅关闭完成'))
})

test('drain 超时: 收尾仍执行且不触发强制退出', async () => {
    const {controller, calls} = buildController({
        drainMs: 80,
        drainTimeoutMs: 20,
        finalizeTimeoutMs: 500,
    })

    await controller.shutdown('SIGTERM')

    assert.equal(calls.closedBrowsers, 1, 'drain 超时后仍应关闭浏览器')
    assert.equal(calls.closedBroker, 1, 'drain 超时后仍应关闭 MQ 并补发待发消息')
    assert.deepEqual(calls.exitCodes, [0])
})

test('重复关闭请求只执行一次', async () => {
    const {controller, calls} = buildController({drainMs: 5})

    await controller.shutdown('SIGTERM')
    await controller.shutdown('SIGINT')

    assert.equal(calls.drained, 1)
    assert.equal(calls.closedBrowsers, 1)
})
