/**
 * 执行指令幂等登记表测试
 * 覆盖 processing/done 状态、可重试重跑、重跑上限、TTL 与容量淘汰
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {
    createExecutionDedupeRegistry,
    DEDUPE_RUN_REASON,
    DEDUPE_SKIP_REASON,
    DEDUPE_UNKNOWN_RETRY_REASON,
} from '../../src/modules/execution/dedupe/execution-dedupe-registry.js'

test('首次受理: 允许执行且无重跑原因', () => {
    const dedupe = createExecutionDedupeRegistry()

    const decision = dedupe.begin(1)

    assert.equal(decision.run, true)
    assert.equal(decision.reason, DEDUPE_RUN_REASON.FIRST)
    assert.equal(decision.retryReason, null)
})

test('已完成: 重复投递跳过执行', () => {
    const dedupe = createExecutionDedupeRegistry()
    dedupe.begin(1)
    dedupe.markDone(1)

    const decision = dedupe.begin(1)

    assert.equal(decision.run, false)
    assert.equal(decision.reason, DEDUPE_SKIP_REASON.DONE)
})

test('结果进入待发队列: 重复投递跳过执行且不进入重跑', () => {
    const dedupe = createExecutionDedupeRegistry()
    dedupe.begin(1)
    dedupe.markResultQueued(1)

    const decision = dedupe.begin(1, {redelivered: true})

    assert.equal(decision.run, false)
    assert.equal(decision.reason, DEDUPE_SKIP_REASON.RESULT_QUEUED)
    assert.equal(decision.retryReason, null)
})

test('本进程执行中: 并发重复投递跳过执行', () => {
    const dedupe = createExecutionDedupeRegistry()
    dedupe.begin(1)

    const decision = dedupe.begin(1)

    assert.equal(decision.run, false)
    assert.equal(decision.reason, DEDUPE_SKIP_REASON.IN_FLIGHT)
})

test('跨进程重投且无本地登记: 允许重跑一次并给出重跑原因', () => {
    const dedupe = createExecutionDedupeRegistry()

    const decision = dedupe.begin(1, {redelivered: true})

    assert.equal(decision.run, true)
    assert.equal(decision.reason, DEDUPE_RUN_REASON.REDELIVERY)
    assert.equal(decision.retryReason, DEDUPE_UNKNOWN_RETRY_REASON)
})

test('可重试失败后重投: 允许重跑一次并保留失败原因', () => {
    const dedupe = createExecutionDedupeRegistry()
    dedupe.begin(1)
    dedupe.markFailed(1, {retryable: true, reason: 'result-publish-failed'})

    const decision = dedupe.begin(1, {redelivered: true})

    assert.equal(decision.run, true)
    assert.equal(decision.reason, DEDUPE_RUN_REASON.RETRYABLE_RETRY)
    assert.equal(decision.retryReason, 'result-publish-failed')
})

test('可重试失败重跑用尽: 再次重投跳过执行', () => {
    const dedupe = createExecutionDedupeRegistry()
    dedupe.begin(1)
    dedupe.markFailed(1, {retryable: true, reason: 'result-publish-failed'})
    dedupe.begin(1, {redelivered: true})
    dedupe.markFailed(1, {retryable: true, reason: 'result-publish-failed'})

    const decision = dedupe.begin(1, {redelivered: true})

    assert.equal(decision.run, false)
    assert.equal(decision.reason, DEDUPE_SKIP_REASON.RETRY_EXHAUSTED)
})

test('不可重试失败后重投: 跳过执行', () => {
    const dedupe = createExecutionDedupeRegistry()
    dedupe.begin(1)
    dedupe.markFailed(1, {retryable: false, reason: 'invalid-payload'})

    const decision = dedupe.begin(1, {redelivered: true})

    assert.equal(decision.run, false)
    assert.equal(decision.reason, DEDUPE_SKIP_REASON.NON_RETRYABLE)
})

test('超出幂等窗口: 重新允许执行', () => {
    let current = 1000
    const dedupe = createExecutionDedupeRegistry({ttlMs: 100, now: () => current})
    dedupe.begin(1)
    dedupe.markDone(1)

    current += 200
    const decision = dedupe.begin(1, {redelivered: true})

    assert.equal(decision.run, true)
    assert.equal(decision.reason, DEDUPE_RUN_REASON.REDELIVERY)
})

test('超过登记上限: 淘汰最早登记', () => {
    const dedupe = createExecutionDedupeRegistry({maxEntries: 2})
    dedupe.begin(1)
    dedupe.markDone(1)
    dedupe.begin(2)
    dedupe.markDone(2)

    dedupe.begin(3)

    assert.equal(dedupe.size, 2)
    const decision = dedupe.begin(1)
    assert.equal(decision.run, true)
})
