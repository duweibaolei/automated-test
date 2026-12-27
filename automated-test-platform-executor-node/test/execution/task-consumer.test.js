/**
 * 任务执行消费者测试
 * 验证浏览器类型校验、executionId 幂等、结果与兜底结果投递失败的消息确认策略
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createTaskExecutionConsumer} from '../../src/modules/execution/consumer/task-consumer.js'
import {createExecutionDedupeRegistry} from '../../src/modules/execution/dedupe/execution-dedupe-registry.js'

/**
 * 构建测试依赖
 *
 * @param {object} [overrides] 覆盖项
 * @returns {object} 依赖集合
 */
function buildDeps(overrides = {}) {
    const calls = {published: [], run: 0, acked: 0, nacked: [], logs: []}
    const deps = {
        config: {
            rabbitMq: {resultRoutingKey: 'execution.result.task-execute'},
            browser: {type: 'chromium'},
        },
        log: {
            debug() {
            },
            info() {
            },
            warn: (message, meta) => calls.logs.push({level: 'warn', message, meta}),
            error: (message, meta) => calls.logs.push({level: 'error', message, meta}),
        },
        resultPublisher: {
            publish: async (payload) => {
                calls.published.push(payload)
            },
        },
        runner: {
            run: async (message) => {
                calls.run += 1
                return {
                    result: {
                        executionId: message.executionId,
                        status: 'passed',
                    },
                }
            },
        },
        semaphore: {
            inFlight: 0, acquire: async () => {
            }, release: () => {
            }
        },
        dedupe: createExecutionDedupeRegistry(),
        ...overrides,
    }
    return {deps, calls}
}

/**
 * 构建消息信封
 *
 * @param {object} message 消息体
 * @param {object} [options] 选项
 * @param {boolean} [options.redelivered] 是否为 broker 重投消息
 * @param {Function} [options.onAck] ACK 时的回调，用于断言确认顺序
 * @returns {object} 消息信封
 */
function envelope(message, {redelivered = false, onAck} = {}) {
    const state = {acked: 0, nacked: []}
    return {
        state,
        body: JSON.stringify(message),
        redelivered,
        ack: () => {
            state.acked += 1
            onAck?.()
        },
        nack: (requeue) => {
            state.nacked.push(requeue)
        },
    }
}

test('浏览器类型不匹配: nack(requeue=false) 且不执行', async () => {
    const {deps, calls} = buildDeps()
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope({executionId: 1, browserType: 'firefox'})

    await consumer.handle(env)

    assert.deepEqual(env.state.nacked, [false])
    assert.equal(env.state.acked, 0)
    assert.equal(calls.run, 0)
})

test('浏览器类型匹配: 正常执行并 ACK', async () => {
    const {deps, calls} = buildDeps()
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope({executionId: 2, browserType: 'CHROMIUM'})

    await consumer.handle(env)

    assert.equal(calls.run, 1)
    assert.equal(env.state.acked, 1)
    assert.equal(calls.published.length, 1)
})

test('未声明浏览器类型 (旧消息): 不限制', async () => {
    const {deps, calls} = buildDeps()
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope({executionId: 3})

    await consumer.handle(env)

    assert.equal(calls.run, 1)
})

test('缺少 executionId: nack(requeue=false)', async () => {
    const {deps, calls} = buildDeps()
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope({browserType: 'chromium'})

    await consumer.handle(env)

    assert.deepEqual(env.state.nacked, [false])
    assert.equal(calls.run, 0)
})

test('结果投递失败: 回传 error 兜底结果后 ACK', async () => {
    let attempts = 0
    const published = []
    const {deps, calls} = buildDeps({
        resultPublisher: {
            publish: async (payload) => {
                attempts += 1
                if (attempts === 1) {
                    throw new Error('发布确认超时')
                }
                published.push(payload)
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope({executionId: 4, browserType: 'chromium'})

    await consumer.handle(env)

    assert.equal(calls.run, 1)
    assert.equal(published.length, 1)
    assert.equal(published[0].status, 'error')
    assert.equal(env.state.acked, 1)
    assert.deepEqual(env.state.nacked, [])
})

test('结果与兜底结果均投递失败: nack(requeue=false) 并告警', async () => {
    const {deps, calls} = buildDeps({
        resultPublisher: {
            publish: async () => {
                throw new Error('RabbitMQ 未连接')
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope({executionId: 5, browserType: 'chromium'})

    await consumer.handle(env)

    assert.equal(calls.run, 1)
    assert.deepEqual(env.state.nacked, [false])
    assert.equal(env.state.acked, 0)
    assert.ok(
        calls.logs.some(
            (log) =>
                log.level === 'error' &&
                log.message.includes('兜底结果均投递失败') &&
                log.meta.executionId === 5,
        ),
    )
})

test('兜底失败后重投: 重跑一次并记录 retryReason', async () => {
    const {deps, calls} = buildDeps({
        resultPublisher: {
            publish: async () => {
                throw new Error('RabbitMQ 未连接')
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    const first = envelope({executionId: 6, browserType: 'chromium'})

    await consumer.handle(first)
    const second = envelope({executionId: 6, browserType: 'chromium'}, {redelivered: true})
    await consumer.handle(second)

    assert.equal(calls.run, 2)
    assert.deepEqual(first.state.nacked, [false])
    assert.deepEqual(second.state.nacked, [false])
    assert.ok(
        calls.logs.some(
            (log) =>
                log.level === 'warn' &&
                log.message === '执行指令重跑' &&
                log.meta.retryReason === 'result-publish-failed',
        ),
    )
})

test('可重试重跑次数用尽: 再次投递只 ACK 不执行', async () => {
    const {deps, calls} = buildDeps({
        resultPublisher: {
            publish: async () => {
                throw new Error('RabbitMQ 未连接')
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    await consumer.handle(envelope({executionId: 61, browserType: 'chromium'}))
    await consumer.handle(
        envelope({executionId: 61, browserType: 'chromium'}, {redelivered: true}),
    )

    const third = envelope({executionId: 61, browserType: 'chromium'}, {redelivered: true})
    await consumer.handle(third)

    assert.equal(calls.run, 2)
    assert.equal(third.state.acked, 1)
    assert.deepEqual(third.state.nacked, [])
    assert.ok(
        calls.logs.some(
            (log) =>
                log.level === 'warn' &&
                log.message === '执行指令已受理，跳过执行' &&
                log.meta.skipReason === 'retry-exhausted',
        ),
    )
})

test('markDone 先于 ACK: ACK 时登记状态已是 done', async () => {
    const dedupe = createExecutionDedupeRegistry()
    const {deps} = buildDeps({dedupe})
    const consumer = createTaskExecutionConsumer(deps)
    const decisions = []
    const env = envelope(
        {executionId: 7, browserType: 'chromium'},
        {onAck: () => decisions.push(dedupe.begin(7))},
    )

    await consumer.handle(env)

    assert.equal(env.state.acked, 1)
    assert.equal(decisions.length, 1)
    assert.equal(decisions[0].run, false)
    assert.equal(decisions[0].reason, 'done')
})

test('本进程执行中重复投递: 直接 ACK 不并发执行', async () => {
    let releaseRunner = () => {
    }
    const running = new Promise((resolve) => {
        releaseRunner = resolve
    })
    const {deps, calls} = buildDeps({
        runner: {
            run: async (message) => {
                calls.run += 1
                await running
                return {result: {executionId: message.executionId, status: 'passed'}}
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    const first = envelope({executionId: 8, browserType: 'chromium'})
    const inFlight = consumer.handle(first)
    await new Promise((resolve) => setImmediate(resolve))

    const duplicate = envelope(
        {executionId: 8, browserType: 'chromium'},
        {redelivered: true},
    )
    await consumer.handle(duplicate)
    releaseRunner()
    await inFlight

    assert.equal(calls.run, 1)
    assert.equal(duplicate.state.acked, 1)
    assert.ok(
        calls.logs.some(
            (log) => log.level === 'warn' && log.meta.skipReason === 'in-flight',
        ),
    )
})

test('跨进程重投: 新进程无登记时重跑一次并记录跨进程原因', async () => {
    const restarted = createExecutionDedupeRegistry()
    const {deps, calls} = buildDeps({dedupe: restarted})
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope(
        {executionId: 9, browserType: 'chromium'},
        {redelivered: true},
    )

    await consumer.handle(env)

    assert.equal(calls.run, 1)
    assert.equal(env.state.acked, 1)
    assert.ok(
        calls.logs.some(
            (log) =>
                log.level === 'warn' &&
                log.message === '执行指令重跑' &&
                log.meta.retryReason === 'cross-process-unknown',
        ),
    )
})

test('调试事件发布失败: 回传 error 兜底结果后 ACK', async () => {
    let attempts = 0
    const published = []
    const {deps} = buildDeps({
        resultPublisher: {
            publish: async (payload) => {
                attempts += 1
                if (attempts === 1) {
                    throw new Error('RabbitMQ 未连接')
                }
                published.push(payload)
            },
        },
        debugRunner: {
            run: async (message, publishEvent) => {
                await publishEvent({executionId: message.executionId, debugEvent: 'step_started'})
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope({executionId: 10, debugSessionId: 66, browserType: 'chromium'})

    await consumer.handle(env)

    assert.equal(published.length, 1)
    assert.equal(published[0].debugEvent, 'FAILED')
    assert.equal(env.state.acked, 1)
})

test('runner 自身异常: 回传一个执行异常结果并 ACK', async () => {
    const published = []
    const {deps} = buildDeps({
        resultPublisher: {
            publish: async (payload) => {
                published.push(payload)
            },
        },
        runner: {
            run: async () => {
                throw new Error('步骤执行失败')
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    const env = envelope({executionId: 11, browserType: 'chromium'})

    await consumer.handle(env)

    assert.equal(published.length, 1)
    assert.equal(published[0].status, 'error')
    assert.match(published[0].errorMessage, /步骤执行失败/)
    assert.equal(env.state.acked, 1)
})

test('同一 executionId 重复投递: 只执行一次且各自 ACK', async () => {
    const {deps, calls} = buildDeps()
    const consumer = createTaskExecutionConsumer(deps)
    const first = envelope({executionId: 12, browserType: 'chromium'})
    const second = envelope({executionId: 12, browserType: 'chromium'})

    await consumer.handle(first)
    await consumer.handle(second)

    assert.equal(calls.run, 1)
    assert.equal(first.state.acked, 1)
    assert.equal(second.state.acked, 1)
    assert.equal(calls.published.length, 1)
})

test('不同 executionId: 各自执行一次', async () => {
    const {deps, calls} = buildDeps()
    const consumer = createTaskExecutionConsumer(deps)

    await consumer.handle(envelope({executionId: 81, browserType: 'chromium'}))
    await consumer.handle(envelope({executionId: 82, browserType: 'chromium'}))

    assert.equal(calls.run, 2)
    assert.equal(calls.published.length, 2)
})

test('结果发布失败已入待发队列: 不回传兜底结果，重投命中幂等只 ACK 不重跑', async () => {
    let publishAttempts = 0
    const {deps, calls} = buildDeps({
        resultPublisher: {
            publish: async () => {
                publishAttempts += 1
                const error = new Error('RabbitMQ 未连接')
                error.resultQueued = true
                throw error
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    const first = envelope({executionId: 131, browserType: 'chromium'})

    await consumer.handle(first)

    assert.equal(calls.run, 1)
    assert.equal(publishAttempts, 1)
    assert.equal(first.state.acked, 0)
    assert.deepEqual(first.state.nacked, [false])
    assert.ok(
        calls.logs.some(
            (log) =>
                log.level === 'warn' &&
                log.message.includes('待发队列') &&
                log.meta.executionId === 131,
        ),
    )

    const redelivered = envelope(
        {executionId: 131, browserType: 'chromium'},
        {redelivered: true},
    )
    await consumer.handle(redelivered)

    assert.equal(calls.run, 1)
    assert.equal(publishAttempts, 1)
    assert.equal(redelivered.state.acked, 1)
    assert.deepEqual(redelivered.state.nacked, [])
    assert.ok(
        calls.logs.some(
            (log) =>
                log.level === 'warn' &&
                log.message === '执行指令已受理，跳过执行' &&
                log.meta.skipReason === 'result-queued',
        ),
    )
})

test('兜底结果已入待发队列: 不再重跑执行，重投命中幂等只 ACK', async () => {
    let runs = 0
    let publishAttempts = 0
    const {deps} = buildDeps({
        runner: {
            run: async () => {
                runs += 1
                throw new Error('步骤执行失败')
            },
        },
        resultPublisher: {
            publish: async () => {
                publishAttempts += 1
                const error = new Error('RabbitMQ 未连接')
                error.resultQueued = true
                throw error
            },
        },
    })
    const consumer = createTaskExecutionConsumer(deps)
    const first = envelope({executionId: 132, browserType: 'chromium'})

    await consumer.handle(first)

    assert.equal(runs, 1)
    assert.equal(publishAttempts, 1)
    assert.equal(first.state.acked, 0)
    assert.deepEqual(first.state.nacked, [false])

    const redelivered = envelope(
        {executionId: 132, browserType: 'chromium'},
        {redelivered: true},
    )
    await consumer.handle(redelivered)

    assert.equal(runs, 1)
    assert.equal(publishAttempts, 1)
    assert.equal(redelivered.state.acked, 1)
    assert.deepEqual(redelivered.state.nacked, [])
})
