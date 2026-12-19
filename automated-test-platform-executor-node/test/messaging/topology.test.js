/**
 * 拓扑声明测试
 * 验证共享指令队列、调试执行队列与调试控制队列的死信参数一致
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {COMMAND_QUEUE_ARGUMENTS, DEAD_LETTER_EXCHANGE,} from '../../src/constants/index.js'
import {assertTopology} from '../../src/modules/messaging/topology.js'

/**
 * 构建记录调用的通道替身
 *
 * @returns {{channel: object, calls: object}} 通道与调用记录
 */
function fakeChannel() {
    const calls = {exchanges: [], queues: [], bindings: []}
    const channel = {
        async assertExchange(name, type, options) {
            calls.exchanges.push({name, type, options})
        },
        async assertQueue(name, options) {
            calls.queues.push({name, options})
        },
        async bindQueue(queue, exchange, routingKey) {
            calls.bindings.push({queue, exchange, routingKey})
        },
    }
    return {channel, calls}
}

/**
 * 测试配置
 */
const config = {
    rabbitMq: {
        exchange: 'atp.integration.execution.exchange',
        commandQueue: 'atp.integration.execution.task.execute',
        commandRoutingKey: 'execution.command.task-execute',
    },
    debug: {
        exchange: 'atp.execution.debug',
        executionQueue: 'atp.execution.task.execute.node.node-1',
        executionRoutingKey: 'execution.task.execute.node.node-1',
        controlQueue: 'atp.debug.control.node-1',
        controlRoutingKey: 'debug.control.node-1',
    },
}

test('共享指令队列保留 TTL、长度与死信参数', async () => {
    const {channel, calls} = fakeChannel()

    await assertTopology(channel, config)

    const commandQueue = calls.queues.find(
        (item) => item.name === config.rabbitMq.commandQueue,
    )
    assert.deepEqual(commandQueue.options.arguments, {
        ...COMMAND_QUEUE_ARGUMENTS,
    })
    assert.equal(
        commandQueue.options.arguments['x-dead-letter-exchange'],
        DEAD_LETTER_EXCHANGE,
    )
})

test('调试执行与调试控制队列补齐死信参数', async () => {
    const {channel, calls} = fakeChannel()

    await assertTopology(channel, config)

    for (const queue of [
        config.debug.executionQueue,
        config.debug.controlQueue,
    ]) {
        const declared = calls.queues.find((item) => item.name === queue)
        assert.equal(
            declared.options.arguments['x-dead-letter-exchange'],
            DEAD_LETTER_EXCHANGE,
            `${queue} 缺少死信交换机参数`,
        )
        assert.ok(
            Object.hasOwn(
                declared.options.arguments,
                'x-dead-letter-routing-key',
            ),
            `${queue} 缺少死信路由键参数`,
        )
    }
})

test('调试队列与共享队列使用相同的死信交换机', async () => {
    const {channel, calls} = fakeChannel()

    await assertTopology(channel, config)

    const exchanges = new Set(
        calls.queues.map(
            (item) => item.options.arguments['x-dead-letter-exchange'],
        ),
    )
    assert.equal(exchanges.size, 1)
    assert.equal([...exchanges][0], DEAD_LETTER_EXCHANGE)
})
