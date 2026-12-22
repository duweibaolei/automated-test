/**
 * 执行日志发布器测试
 * 覆盖日志投递、序号递增、发布开关和失败降级
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'
import {createLogPublisher} from '../../../src/modules/execution/result/log-publisher.js'

/**
 * 构造静默日志器
 *
 * @returns {object} 日志器
 */
function silentLogger() {
    const entries = []
    return {
        entries,
        info: () => {
        },
        warn: (...args) => entries.push(['warn', ...args]),
        error: (...args) => entries.push(['error', ...args]),
        debug: () => {
        },
    }
}

/**
 * 构造记录型 broker
 *
 * @param {Error|null} failure 期望抛出的异常
 * @returns {object} broker 实例
 */
function recordingBroker(failure = null) {
    const published = []
    return {
        published,
        publishTransient: async (routingKey, payload) => {
            if (failure) {
                throw failure
            }
            published.push({routingKey, payload})
        },
    }
}

test('启用时按路由键发布结构化日志且序号递增', async () => {
    const broker = recordingBroker()
    const publisher = createLogPublisher({
        config: {log: {publishEnabled: true, routingKey: 'execution.log'}},
        log: silentLogger(),
        publishTransient: broker.publishTransient,
    })

    await publisher.publish({
        executionId: 7,
        taskId: 3,
        caseNo: 'CASE-1',
        level: 'info',
        message: '开始执行用例',
    })
    await publisher.publish({
        executionId: 7,
        taskId: 3,
        caseNo: 'CASE-1',
        level: 'warn',
        message: '步骤 2 失败',
        stepOrder: 2,
    })

    assert.equal(broker.published.length, 2)
    const [first, second] = broker.published
    assert.equal(first.routingKey, 'execution.log')
    assert.equal(first.payload.executionId, 7)
    assert.equal(first.payload.message, '开始执行用例')
    assert.match(first.payload.time, /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}$/)
    assert.ok(second.payload.seq > first.payload.seq)
    assert.equal(second.payload.stepOrder, 2)
    assert.equal(second.payload.level, 'warn')
})

test('关闭发布时不投递', async () => {
    const broker = recordingBroker()
    const publisher = createLogPublisher({
        config: {log: {publishEnabled: false, routingKey: 'execution.log'}},
        log: silentLogger(),
        publishTransient: broker.publishTransient,
    })

    await publisher.publish({executionId: 7, message: '开始执行用例'})

    assert.equal(broker.published.length, 0)
})

test('发布失败只告警, 不向执行链抛错', async () => {
    const log = silentLogger()
    const publisher = createLogPublisher({
        config: {log: {publishEnabled: true, routingKey: 'execution.log'}},
        log,
        publishTransient: recordingBroker(new Error('offline')).publishTransient,
    })

    await publisher.publish({executionId: 7, message: '开始执行用例'})

    assert.equal(log.entries.filter(([level]) => level === 'warn').length, 1)
})

test('缺少执行记录 ID 时跳过', async () => {
    const broker = recordingBroker()
    const publisher = createLogPublisher({
        config: {log: {publishEnabled: true, routingKey: 'execution.log'}},
        log: silentLogger(),
        publishTransient: broker.publishTransient,
    })

    await publisher.publish({executionId: null, message: '开始执行用例'})

    assert.equal(broker.published.length, 0)
})
