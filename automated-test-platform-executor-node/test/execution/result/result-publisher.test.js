/**
 * 执行结果发布器测试
 * 验证结果消息按配置路由键投递到发布函数
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createResultPublisher} from '../../../src/modules/execution/result/result-publisher.js'

test('结果发布器按配置路由键投递结果消息', async () => {
    const calls = []
    const publisher = createResultPublisher({
        routingKey: 'execution.result.test',
        publish: async (routingKey, payload) => {
            calls.push({routingKey, payload})
        },
    })

    await publisher.publish({executionId: 1, status: 'passed'})

    assert.deepEqual(calls, [{
        routingKey: 'execution.result.test',
        payload: {executionId: 1, status: 'passed'},
    }])
})
