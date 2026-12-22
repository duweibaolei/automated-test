/**
 * 重连退避测试
 * 验证间隔按指数递增、受上限约束并落在抖动范围内
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {computeBackoffDelay} from '../../src/shared/backoff.js'

test('无抖动时间隔按指数递增', () => {
    const delays = [0, 1, 2, 3].map((attempt) =>
        computeBackoffDelay({
            attempt,
            baseMs: 1000,
            maxMs: 60000,
            jitterRatio: 0,
        }),
    )

    assert.deepEqual(delays, [1000, 2000, 4000, 8000])
})

test('超过上限后固定在上限', () => {
    const delay = computeBackoffDelay({
        attempt: 10,
        baseMs: 1000,
        maxMs: 30000,
        jitterRatio: 0,
    })

    assert.equal(delay, 30000)
})

test('抖动不超过上下限', () => {
    for (const random of [0, 0.5, 1]) {
        const delay = computeBackoffDelay({
            attempt: 2,
            baseMs: 1000,
            maxMs: 10000,
            jitterRatio: 0.2,
            random: () => random,
        })
        assert.ok(delay >= 1000, `延迟 ${delay} 低于基础值`)
        assert.ok(delay <= 10000, `延迟 ${delay} 超过上限`)
    }
})

test('非法配置按基础值兜底', () => {
    assert.equal(
        computeBackoffDelay({
            attempt: 0,
            baseMs: 0,
            maxMs: 0,
            jitterRatio: 0,
        }),
        1,
    )
})
