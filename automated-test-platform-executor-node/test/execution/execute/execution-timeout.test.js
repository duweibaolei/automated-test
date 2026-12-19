/**
 * 执行总时长上限测试
 * 验证超时后停止后续步骤、关闭浏览器会话并回传超时错误
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createExecutionRunner} from '../../../src/modules/execution/execute/execution-runner.js'
import {createLogger} from '../../../src/shared/logger.js'
import {createStubBrowserManager, createStubPage,} from '../../../testutils/stub-page.js'

const log = createLogger('test', 'error')

/**
 * 构建配置
 *
 * @param {number} executionTimeoutMs 执行总时长上限
 * @returns {object} 配置
 */
function buildConfig(executionTimeoutMs) {
    return {
        node: {maxSchemaVersion: 2, executionTimeoutMs},
        browser: {
            type: 'chromium',
            defaultStepTimeoutMs: 30000,
            navigationTimeoutMs: 30000,
        },
    }
}

/**
 * 构造消息
 *
 * @param {object[]} steps 步骤
 * @returns {object} 消息
 */
function buildMessage(steps) {
    return {
        taskId: 1,
        executionId: 301,
        caseNo: 'TC-0001',
        schemaVersion: 2,
        baseUrl: 'https://example.com',
        variables: [],
        steps,
    }
}

test('超过执行总时长后停止后续步骤并回传超时错误', async () => {
    const page = createStubPage()
    const originalGoto = page.goto
    page.goto = async (...args) => {
        // 单步耗时超过总时长上限，模拟卡住的步骤
        await new Promise((resolve) => setTimeout(resolve, 60))
        await originalGoto(...args)
    }
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({
        config: buildConfig(30),
        log,
        browserManager,
    })

    const {result} = await runner.run(
        buildMessage([
            {stepOrder: 1, actionType: 'navigate', actionValue: '/slow'},
            {stepOrder: 2, actionType: 'navigate', actionValue: '/next'},
        ]),
    )

    assert.equal(result.status, 'error')
    assert.match(result.errorMessage, /执行超时/)
    assert.equal(result.steps.length, 1, '超时后不应继续执行后续步骤')
    assert.ok(browserManager.state.closed >= 1)
})

test('未超过总时长时正常执行完成', async () => {
    const page = createStubPage()
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({
        config: buildConfig(5000),
        log,
        browserManager,
    })

    const {result} = await runner.run(
        buildMessage([
            {stepOrder: 1, actionType: 'navigate', actionValue: '/login'},
        ]),
    )

    assert.equal(result.status, 'passed')
    assert.equal(result.steps.length, 1)
})

test('配置为 0 时不限制执行时长', async () => {
    const page = createStubPage()
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({
        config: buildConfig(0),
        log,
        browserManager,
    })

    const {result} = await runner.run(
        buildMessage([
            {stepOrder: 1, actionType: 'navigate', actionValue: '/login'},
        ]),
    )

    assert.equal(result.status, 'passed')
})
