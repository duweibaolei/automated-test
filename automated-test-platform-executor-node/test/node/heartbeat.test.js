/**
 * 心跳上报测试
 * 验证心跳负载结构、断线丢弃计数与不进入结果待发队列
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createHeartbeat} from '../../src/modules/node/heartbeat.js'

/**
 * 构建心跳依赖
 *
 * @param {object} [overrides] 覆盖项
 * @returns {{heartbeat: object, calls: object}} 心跳实例与调用记录
 */
function buildHeartbeat(overrides = {}) {
    const calls = {published: [], droppedEvents: []}
    const heartbeat = createHeartbeat({
        config: {
            node: {
                id: 'node-1',
                concurrency: 2,
                maxSchemaVersion: 2,
                heartbeatRoutingKey: 'execution.node.heartbeat',
                heartbeatIntervalMs: 60000,
            },
            browser: {type: 'chromium'},
        },
        log: {
            debug() {
            }, info() {
            }, warn() {
            }, error() {
            }
        },
        publish: async (routingKey, payload) => {
            if (overrides.offline) {
                calls.droppedEvents.push(payload.event)
                throw new Error('RabbitMQ 未连接')
            }
            calls.published.push({routingKey, payload})
        },
        snapshot: () => ({inFlight: 1, browsers: [], errorCount: 2}),
        ...overrides,
    })
    return {heartbeat, calls}
}

test('心跳负载包含节点标识、并发与运行态快照', async () => {
    const {heartbeat, calls} = buildHeartbeat()

    await heartbeat.report('heartbeat')

    assert.equal(calls.published.length, 1)
    assert.equal(calls.published[0].routingKey, 'execution.node.heartbeat')
    const payload = calls.published[0].payload
    assert.equal(payload.event, 'heartbeat')
    assert.equal(payload.nodeId, 'node-1')
    assert.equal(payload.concurrency, 2)
    assert.equal(payload.schemaVersion, 2)
    assert.equal(payload.browserType, 'chromium')
    assert.equal(payload.inFlight, 1)
    assert.equal(payload.errorCount, 2)
    assert.equal(typeof payload.timestamp, 'string')
})

test('断线时心跳直接丢弃并累计, 不抛异常', async () => {
    const {heartbeat, calls} = buildHeartbeat({offline: true})

    await heartbeat.report('registered')
    await heartbeat.report('heartbeat')
    await heartbeat.report('heartbeat')

    assert.equal(calls.droppedEvents.length, 3)
    assert.equal(calls.published.length, 0)
    assert.equal(heartbeat.dropped, 3)
})

test('重启心跳后丢弃计数保留, 连接恢复后继续上报', async () => {
    let offline = true
    const published = []
    const heartbeat = createHeartbeat({
        config: {
            node: {
                id: 'node-2',
                concurrency: 1,
                maxSchemaVersion: 2,
                heartbeatRoutingKey: 'execution.node.heartbeat',
                heartbeatIntervalMs: 60000,
            },
            browser: {type: 'chromium'},
        },
        log: {
            debug() {
            }, info() {
            }, warn() {
            }, error() {
            }
        },
        publish: async (routingKey, payload) => {
            if (offline) {
                throw new Error('RabbitMQ 未连接')
            }
            published.push(payload)
        },
    })

    await heartbeat.report('heartbeat')
    offline = false
    await heartbeat.report('heartbeat')

    assert.equal(heartbeat.dropped, 1)
    assert.equal(published.length, 1)
})
