/**
 * 消息发布器测试
 * 验证单条发布确认、失败只影响该条消息、瞬时消息不进入待发队列
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createPublisher} from '../../src/modules/messaging/publisher.js'
import {loadConfig} from '../../src/config/index.js'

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

/**
 * 构建记录发布的确认通道替身
 *
 * @param {Set<string>} rejectedKeys 需要 nack 的路由键
 * @returns {{channel: object, published: object[]}} 通道与发布记录
 */
function fakeChannel(rejectedKeys = new Set()) {
    const published = []
    const channel = {
        publish(exchange, routingKey, body, options, callback) {
            published.push({exchange, routingKey, body, options})
            const error = rejectedKeys.has(routingKey)
                ? new Error('发布确认失败')
                : null
            setImmediate(() => callback(error))
            return true
        },
        // 单条确认实现不应再依赖整通道等待
        waitForConfirms() {
            throw new Error('不应调用整通道等待确认')
        },
    }
    return {channel, published}
}

/**
 * 构建发布配置
 *
 * @returns {object} 配置
 */
function buildConfig() {
    // 节点上传令牌为必填项, 测试显式注入避免启动校验失败
    const config = loadConfig({EXEC_NODE_TOKEN: 'test-node-token'})
    config.rabbitMq.outbox = {filePath: null, maxEntries: 10}
    return config
}

test('并发发布中单条 nack 只让该条失败, 其余消息正常确认', async () => {
    const publisher = createPublisher({
        config: buildConfig(),
        log: silentLogger(),
    })
    const {channel, published} = fakeChannel(
        new Set(['execution.result.slow']),
    )
    publisher.attach(channel)

    const results = await Promise.allSettled([
        publisher.publish('execution.result.ok-1', {executionId: 1}),
        publisher.publish('execution.result.slow', {executionId: 2}),
        publisher.publish('execution.result.ok-2', {executionId: 3}),
    ])

    assert.deepEqual(
        results.map((item) => item.status),
        ['fulfilled', 'rejected', 'fulfilled'],
    )
    assert.equal(published.length, 3)
    // 只有失败的那条进入待发队列
    assert.equal(publisher.pending, 1)
})

test('发布确认失败的消息进入待发队列, 重连后可补发', async () => {
    const publisher = createPublisher({
        config: buildConfig(),
        log: silentLogger(),
    })
    const failing = fakeChannel(new Set(['execution.result.task-execute']))
    publisher.attach(failing.channel)

    let publishError = null
    try {
        await publisher.publish('execution.result.task-execute', {executionId: 9})
    } catch (error) {
        publishError = error
    }
    assert.match(publishError.message, /发布确认失败/)
    assert.equal(publishError.resultQueued, true)
    assert.equal(publisher.pending, 1)

    publisher.detach()
    const recovered = fakeChannel()
    publisher.attach(recovered.channel)
    await publisher.flush()

    assert.equal(recovered.published.length, 1)
    assert.equal(publisher.pending, 0)
})

test('瞬时消息断线时直接失败且不进入待发队列', async () => {
    const publisher = createPublisher({
        config: buildConfig(),
        log: silentLogger(),
    })

    await assert.rejects(
        () => publisher.publishTransient('execution.node.heartbeat', {}),
        /未连接/,
    )
    assert.equal(publisher.pending, 0)
})

test('离线发布结果: 进入待发队列并标记 resultQueued', async () => {
    const publisher = createPublisher({
        config: buildConfig(),
        log: silentLogger(),
    })

    let publishError = null
    try {
        await publisher.publish('execution.result.task-execute', {executionId: 12})
    } catch (error) {
        publishError = error
    }

    assert.equal(publishError?.resultQueued, true)
    assert.equal(publisher.pending, 1)
})
