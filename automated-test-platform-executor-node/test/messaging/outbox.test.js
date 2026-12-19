/**
 * 待发队列测试
 * 验证落盘重放、容量上限、损坏文件容错与补发失败保留队首
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'

import {createOutbox} from '../../src/modules/messaging/outbox.js'

/**
 * 创建临时待发文件路径
 *
 * @returns {string} 文件路径
 */
function temporaryFile() {
    const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'atp-outbox-test-'))
    return path.join(directory, 'outbox.json')
}

/**
 * 构建测试日志器
 *
 * @returns {object} 日志器
 */
function silentLogger() {
    return {
        debug() {
        }, info() {
        }, warn() {
        }, error() {
        }
    }
}

test('离线入队先落盘: 重建实例后仍能补发且只补发一次', async () => {
    const filePath = temporaryFile()
    const offline = createOutbox({
        log: silentLogger(),
        publish: async () => {
            throw new Error('RabbitMQ 未连接')
        },
        isReady: () => false,
        filePath,
        maxEntries: 10,
    })

    offline.enqueue('execution.result.task-execute', {
        executionId: 101,
        status: 'passed',
    })
    assert.equal(fs.existsSync(filePath), true)

    const published = []
    const restarted = createOutbox({
        log: silentLogger(),
        publish: async (routingKey, payload) => {
            published.push({routingKey, payload})
        },
        isReady: () => true,
        filePath,
        maxEntries: 10,
    })

    assert.equal(restarted.pending, 1)
    await restarted.flush()

    assert.equal(published.length, 1)
    assert.equal(published[0].payload.executionId, 101)
    assert.equal(restarted.pending, 0)
    assert.deepEqual(JSON.parse(fs.readFileSync(filePath, 'utf8')), [])

    // 再次补发不会重复投递
    await restarted.flush()
    assert.equal(published.length, 1)
})

test('补发失败保留队首: 已成功的不重复投递', async () => {
    const filePath = temporaryFile()
    const published = []
    let fail = false
    const outbox = createOutbox({
        log: silentLogger(),
        publish: async (routingKey, payload) => {
            if (fail) {
                throw new Error('发布确认超时')
            }
            published.push(payload.executionId)
        },
        isReady: () => true,
        filePath,
        maxEntries: 10,
    })

    outbox.enqueue('execution.result.task-execute', {executionId: 1})
    outbox.enqueue('execution.result.task-execute', {executionId: 2})

    await outbox.flush()
    assert.deepEqual(published, [1, 2])
    assert.equal(outbox.pending, 0)

    outbox.enqueue('execution.result.task-execute', {executionId: 3})
    outbox.enqueue('execution.result.task-execute', {executionId: 4})
    fail = true
    await assert.rejects(() => outbox.flush())
    assert.equal(outbox.pending, 2)

    fail = false
    await outbox.flush()
    assert.deepEqual(published, [1, 2, 3, 4])
})

test('超过容量上限时丢弃最早消息并继续落盘', () => {
    const filePath = temporaryFile()
    const outbox = createOutbox({
        log: silentLogger(),
        publish: async () => {
        },
        isReady: () => false,
        filePath,
        maxEntries: 2,
    })

    outbox.enqueue('execution.result.task-execute', {executionId: 1})
    outbox.enqueue('execution.result.task-execute', {executionId: 2})
    outbox.enqueue('execution.result.task-execute', {executionId: 3})

    assert.equal(outbox.pending, 2)
    const persisted = JSON.parse(fs.readFileSync(filePath, 'utf8'))
    assert.deepEqual(
        persisted.map((item) => item.payload.executionId),
        [2, 3],
    )
})

test('待发文件损坏时按空队列启动, 不阻断节点启动', () => {
    const filePath = temporaryFile()
    fs.writeFileSync(filePath, '{不是合法 JSON', 'utf8')

    const outbox = createOutbox({
        log: silentLogger(),
        publish: async () => {
        },
        isReady: () => false,
        filePath,
        maxEntries: 3,
    })

    assert.equal(outbox.pending, 0)
})

test('未配置文件路径时保持内存语义', async () => {
    const published = []
    const outbox = createOutbox({
        log: silentLogger(),
        publish: async (routingKey, payload) => {
            published.push(payload.executionId)
        },
        isReady: () => true,
    })

    outbox.enqueue('execution.result.task-execute', {executionId: 9})
    await outbox.flush()

    assert.deepEqual(published, [9])
    assert.equal(outbox.pending, 0)
})
