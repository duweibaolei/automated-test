/**
 * 任务取消测试
 * 覆盖取消登记表、取消指令消费者与执行编排的取消检查点
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createCancelConsumer} from '../../../src/modules/execution/cancel/cancel-consumer.js'
import {createExecutionCancellations} from '../../../src/modules/execution/cancel/execution-cancellations.js'
import {createExecutionRunner} from '../../../src/modules/execution/execute/execution-runner.js'
import {createLogger} from '../../../src/shared/logger.js'
import {createStubBrowserManager, createStubPage,} from '../../../testutils/stub-page.js'

const log = createLogger('test', 'error')

const config = {
    node: {maxSchemaVersion: 2},
    browser: {
        type: 'chromium',
        defaultStepTimeoutMs: 30000,
        navigationTimeoutMs: 30000,
    },
}

/**
 * 构造消息信封
 *
 * @param {object} message 消息体
 * @returns {object} 消息信封
 */
function envelope(message) {
    const state = {acked: 0, nacked: []}
    return {
        state,
        body: typeof message === 'string' ? message : JSON.stringify(message),
        ack: () => {
            state.acked += 1
        },
        nack: (requeue) => {
            state.nacked.push(requeue)
        },
    }
}

/**
 * 构造 v2 消息
 *
 * @param {number} executionId 执行记录 ID
 * @param {object[]} steps 步骤
 * @returns {object} 消息
 */
function buildMessage(executionId, steps) {
    return {
        taskId: 1,
        executionId,
        caseNo: 'TC-0001',
        schemaVersion: 2,
        baseUrl: 'https://example.com',
        variables: [],
        steps,
    }
}

test('取消登记表: 取消回调被触发, 未跟踪的执行在跟踪时即为已取消', () => {
    const cancellations = createExecutionCancellations({log})

    assert.equal(cancellations.requestCancel(1), false)
    let handled = 0
    const handle = cancellations.track(1)
    handle.subscribe(() => {
        handled += 1
    })

    assert.equal(handle.isCancelled(), true)
    assert.equal(handled, 0)

    const other = cancellations.track(2)
    assert.equal(other.isCancelled(), false)
    assert.equal(cancellations.requestCancel(2), true)
    assert.equal(other.isCancelled(), true)
})

test('取消指令消费者: 合法消息 ACK 并登记, 非法消息 NACK 不重入队', async () => {
    const cancellations = createExecutionCancellations({log})
    const consumer = createCancelConsumer({log, cancellations})
    const handle = cancellations.track(11)

    const valid = envelope({executionId: 11, taskId: 3, reason: '用户取消'})
    await consumer.handle(valid)

    assert.equal(handle.isCancelled(), true)
    assert.equal(valid.state.acked, 1)
    assert.deepEqual(valid.state.nacked, [])

    const invalid = envelope({taskId: 3})
    await consumer.handle(invalid)
    assert.equal(invalid.state.acked, 0)
    assert.deepEqual(invalid.state.nacked, [false])

    const broken = envelope('{不是合法 JSON')
    await consumer.handle(broken)
    assert.equal(broken.state.acked, 0)
    assert.deepEqual(broken.state.nacked, [false])
})

test('执行开始前已取消: 不打开浏览器并直接回传 cancelled', async () => {
    const cancellations = createExecutionCancellations({log})
    const page = createStubPage()
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({
        config,
        log,
        browserManager,
        cancellations,
    })
    cancellations.requestCancel(21)

    const {result} = await runner.run(
        buildMessage(21, [
            {stepOrder: 1, actionType: 'navigate', actionValue: '/login'},
        ]),
    )

    assert.equal(result.status, 'cancelled')
    assert.equal(result.steps.length, 0)
    assert.match(result.errorMessage, /已被取消/)
    assert.equal(browserManager.state.opened, 0)
})

test('步骤间收到取消: 停止后续步骤并关闭浏览器会话', async () => {
    const cancellations = createExecutionCancellations({log})
    const page = createStubPage()
    const originalGoto = page.goto
    page.goto = async (...args) => {
        await originalGoto(...args)
        // 第一步执行期间收到取消，模拟取消先于下一步骤到达
        cancellations.requestCancel(22)
    }
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({
        config,
        log,
        browserManager,
        cancellations,
    })

    const {result} = await runner.run(
        buildMessage(22, [
            {stepOrder: 1, actionType: 'navigate', actionValue: '/login'},
            {stepOrder: 2, actionType: 'navigate', actionValue: '/home'},
            {stepOrder: 3, actionType: 'navigate', actionValue: '/order'},
        ]),
    )

    assert.equal(result.status, 'cancelled')
    assert.equal(result.steps.length, 1)
    assert.equal(
        page.calls.filter((call) => call.op === 'goto').length,
        1,
        '取消后不应继续执行后续步骤',
    )
    assert.equal(browserManager.state.closed >= 1, true, '取消后应关闭浏览器会话')
})

test('取消指令: 19 位雪花 ID 按字符串精确匹配', async () => {
    const cancellations = createExecutionCancellations({log})
    const consumer = createCancelConsumer({log, cancellations})
    const executionId = '2133620277064216578'
    let cancelled = 0
    const handle = cancellations.track(executionId)
    handle.subscribe(() => {
        cancelled += 1
    })

    const near = envelope({executionId: '2133620277064216600', taskId: 1})
    await consumer.handle(near)
    assert.equal(near.state.acked, 1)
    assert.equal(cancelled, 0)
    assert.equal(handle.isCancelled(), false)

    const valid = envelope({executionId, taskId: '2133620277064216578'})
    await consumer.handle(valid)
    assert.equal(valid.state.acked, 1)
    assert.equal(cancelled, 1)
    assert.equal(handle.isCancelled(), true)
})

test('取消指令: 取消先到则终止执行, 执行先完成则取消不影响结果', async () => {
    const cancellations = createExecutionCancellations({log})
    const consumer = createCancelConsumer({log, cancellations})

    // 取消先到: 执行开始前的取消标记在跟踪时立即生效
    const early = envelope({executionId: '2133620277064216578'})
    await consumer.handle(early)
    const started = cancellations.track('2133620277064216578')
    assert.equal(started.isCancelled(), true)

    // 执行先完成: 释放跟踪后取消只登记标记, 不再触发取消回调
    const finished = cancellations.track('2133620277064216579')
    let finishedCancelled = 0
    finished.subscribe(() => {
        finishedCancelled += 1
    })
    finished.release()

    const late = envelope({executionId: '2133620277064216579'})
    await consumer.handle(late)

    assert.equal(late.state.acked, 1)
    // 已结束的执行只保留取消标记到 TTL 到期，不再触发取消回调
    assert.equal(finishedCancelled, 0)
})
