/**
 * MQ 消费订阅登记表测试
 * 验证通用订阅、通道绑定、取消订阅与重连恢复
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createConsumerRegistry} from '../../../src/modules/messaging/consumer/consumer-registry.js'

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
 * 构建消费通道替身
 *
 * @returns {object} 通道替身
 */
function fakeChannel() {
    const calls = {consume: [], cancel: [], delivered: []}
    let tagIndex = 0
    return {
        calls,
        async consume(queue, onMessage, options) {
            tagIndex += 1
            calls.consume.push({queue, options, onMessage})
            return {consumerTag: `tag-${tagIndex}`}
        },
        async cancel(tag) {
            calls.cancel.push(tag)
        },
    }
}

test('通道未就绪时登记订阅，绑定后启动消费并接收消息', async () => {
    const registry = createConsumerRegistry({log: silentLogger()})
    const received = []
    await registry.subscribe({
        queue: 'q.task',
        label: '执行指令',
        handler: async (envelope) => {
            received.push(envelope.body)
            envelope.ack()
        },
    })
    assert.deepEqual(registry.list(), ['q.task'])

    const channel = fakeChannel()
    const acked = []
    channel.calls.delivered = acked
    await registry.attach({
        ...channel,
        consume(queue, onMessage, options) {
            const result = channel.consume(queue, onMessage, options)
            return result
        },
        ack(message) {
            acked.push(message)
        },
    })

    assert.equal(channel.calls.consume.length, 1)
    assert.equal(channel.calls.consume[0].queue, 'q.task')
    assert.deepEqual(channel.calls.consume[0].options, {noAck: false})

    const handlerMessage = {
        content: Buffer.from(JSON.stringify({executionId: 1}), 'utf8'),
        fields: {redelivered: false, deliveryTag: 7},
    }
    channel.calls.consume[0].onMessage(handlerMessage)
    await new Promise((resolve) => setImmediate(resolve))

    assert.deepEqual(received, ['{"executionId":1}'])
    assert.equal(acked.length, 1)
})

test('注销订阅会取消消费标签，重连后按登记恢复订阅', async () => {
    const registry = createConsumerRegistry({log: silentLogger()})
    await registry.subscribe({
        queue: 'q.task',
        label: '执行指令',
        handler: async () => {
        },
    })
    const firstChannel = fakeChannel()
    await registry.attach(firstChannel)
    assert.equal(firstChannel.calls.consume.length, 1)

    registry.detach()
    const secondChannel = fakeChannel()
    await registry.attach(secondChannel)
    assert.equal(secondChannel.calls.consume.length, 1)

    await registry.unsubscribe('q.task')
    assert.deepEqual(secondChannel.calls.cancel, ['tag-1'])
    assert.deepEqual(registry.list(), [])
})
