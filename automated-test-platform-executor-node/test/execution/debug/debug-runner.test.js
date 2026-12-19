/**
 * 调试执行器发布异常测试
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createDebugRunner} from '../../../src/modules/execution/debug/debug-runner.js'

test('预检失败事件发布失败只记录告警，不中断调试返回', async () => {
    const runner = createDebugRunner({
        config: {
            node: {maxSchemaVersion: 1},
            browser: {type: 'chromium'},
        },
        log: {
            debug() {
            }, info() {
            }, warn() {
            }, error() {
            }
        },
        browserManager: {
            openSession: async () => {
                throw new Error('预检失败时不应打开浏览器')
            },
        },
    })
    let attempts = 0

    const summary = await runner.run(
        {executionId: 1, debugSessionId: 2, schemaVersion: 99},
        async () => {
            attempts += 1
            throw new Error('RabbitMQ 未连接')
        },
    )

    assert.equal(attempts, 1)
    assert.equal(summary.status, 'failed')
})
