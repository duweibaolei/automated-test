/**
 * 并发信号量测试
 * 验证并发上限、等待队列、释放移交与 drain 超时
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createSemaphore} from '../../src/modules/node/semaphore.js'

test('并发位达到上限后进入等待, 释放后移交给等待者', async () => {
    const semaphore = createSemaphore(1)

    await semaphore.acquire()
    assert.equal(semaphore.inFlight, 1)

    let acquired = false
    const waiting = semaphore.acquire().then(() => {
        acquired = true
    })
    await new Promise((resolve) => setTimeout(resolve, 5))
    assert.equal(acquired, false, '达到上限时不应立即获取')

    semaphore.release()
    await waiting
    assert.equal(acquired, true)
    assert.equal(semaphore.inFlight, 1)
    semaphore.release()
})

test('drain 等待全部并发位释放', async () => {
    const semaphore = createSemaphore(2)
    await semaphore.acquire()
    await semaphore.acquire()

    const drain = semaphore.drain(500)
    setTimeout(() => {
        semaphore.release()
        semaphore.release()
    }, 20)

    assert.equal(await drain, true)
    assert.equal(semaphore.inFlight, 0)
})

test('drain 超时返回 false 且保留占用数', async () => {
    const semaphore = createSemaphore(1)
    await semaphore.acquire()

    const drained = await semaphore.drain(20)

    assert.equal(drained, false)
    assert.equal(semaphore.inFlight, 1)
    semaphore.release()
})
