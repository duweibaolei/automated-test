/**
 * 执行编排器测试
 * 覆盖预检、步骤执行、失败续跑、结果时间和敏感信息脱敏
 *
 * @Author ByDWL
 */

import {test} from 'node:test'
import assert from 'node:assert/strict'

import {createExecutionRunner} from '../../../src/modules/execution/execute/execution-runner.js'
import {createLogger} from '../../../src/shared/logger.js'
import {createStubBrowserManager, createStubPage,} from '../../../testutils/stub-page.js'

const config = {
    node: {maxSchemaVersion: 2},
    browser: {
        type: 'chromium',
        defaultStepTimeoutMs: 30000,
        navigationTimeoutMs: 30000,
    },
}

const log = createLogger('test', 'error')

/**
 * 构造 v2 消息
 *
 * @param {object[]} steps 步骤
 * @param {object} [overrides] 覆盖字段
 * @returns {object} 消息
 */
function buildMessage(steps, overrides = {}) {
    return {
        taskId: 1,
        executionId: 200,
        caseNo: 'TC-0001',
        schemaVersion: 2,
        baseUrl: 'https://example.com',
        variables: [{key: 'username', value: 'tester'}],
        steps,
        ...overrides,
    }
}

test('全部步骤通过时整体通过并逐条回填', async () => {
    const page = createStubPage({texts: {'#welcome': '欢迎 tester'}})
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({config, log, browserManager})

    const {result} = await runner.run(
        buildMessage(
            [
                {stepOrder: 1, actionType: 'navigate', actionValue: '/login'},
                {
                    stepOrder: 2,
                    actionType: 'fill',
                    actionValue: '${username}',
                    locatorType: 'css',
                    locatorValue: '#username',
                },
                {
                    stepOrder: 3,
                    actionType: 'assertText',
                    assertValue: '${welcome}',
                    locatorType: 'css',
                    locatorValue: '#welcome',
                },
            ],
            {caseData: {welcome: '欢迎'}},
        ),
    )

    assert.equal(result.status, 'passed')
    assert.equal(result.failedStep, null)
    assert.equal(result.steps.length, 3)
    assert.equal(result.steps[0].locatorUsed, null)
    assert.equal(result.steps[1].assertPassed, null)
    assert.equal(result.steps[2].assertPassed, 1)
    assert.equal(
        page.calls.find((call) => call.op === 'goto').url,
        'https://example.com/login',
    )
    assert.equal(page.calls.find((call) => call.op === 'fill').value, 'tester')
    assert.equal(browserManager.state.closed, 1)
})

test('单步失败不中断后续步骤，整体失败且 failedStep 为首个失败序号', async () => {
    const page = createStubPage({texts: {'#welcome': '别的文案'}})
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({config, log, browserManager})

    const {result} = await runner.run(
        buildMessage([
            {
                stepOrder: 1,
                actionType: 'navigate',
                actionValue: 'https://example.com/login',
            },
            {
                stepOrder: 2,
                actionType: 'assertText',
                assertValue: '欢迎',
                locatorType: 'css',
                locatorValue: '#welcome',
            },
            {
                stepOrder: 3,
                actionType: 'click',
                locatorType: 'css',
                locatorValue: '#submit',
            },
        ]),
    )

    assert.equal(result.status, 'failed')
    assert.equal(result.failedStep, 2)
    assert.equal(result.steps.length, 3)
    assert.equal(result.steps[1].assertPassed, 0)
    assert.match(result.steps[1].errorMessage, /断言未通过/)
    assert.equal(result.steps[2].errorMessage, null)
    assert.match(result.errorMessage, /步骤 2/)
})

test('预检失败时不打开浏览器且返回异常', async () => {
    const page = createStubPage()
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({config, log, browserManager})

    const {result} = await runner.run({
        taskId: 1,
        executionId: 201,
        schemaVersion: 1,
        steps: [
            {stepOrder: 1, actionType: 'navigate', actionValue: '/login'},
        ],
    })

    assert.equal(result.status, 'error')
    assert.equal(result.failedStep, null)
    assert.deepEqual(result.steps, [])
    assert.match(result.errorMessage, /CONTEXT_MISSING/)
    assert.equal(browserManager.state.opened, 0)
})

test('不支持的动作类型记为步骤失败但不静默通过', async () => {
    const page = createStubPage()
    const browserManager = createStubBrowserManager(page)
    const runner = createExecutionRunner({config, log, browserManager})

    const {result} = await runner.run(
        buildMessage([
            {
                stepOrder: 1,
                actionType: 'teleport',
                locatorType: 'css',
                locatorValue: '#a',
            },
        ]),
    )

    assert.equal(result.status, 'failed')
    assert.equal(result.failedStep, 1)
    assert.match(result.steps[0].errorMessage, /不支持的动作类型/)
})

test('浏览器会话异常时返回异常且包含已执行步骤', async () => {
    const browserManager = {
        async openSession() {
            throw new Error('浏览器启动失败')
        },
    }
    const runner = createExecutionRunner({config, log, browserManager})

    const {result} = await runner.run(
        buildMessage([
            {
                stepOrder: 1,
                actionType: 'navigate',
                actionValue: 'https://example.com',
            },
        ]),
    )

    assert.equal(result.status, 'error')
    assert.match(result.errorMessage, /浏览器启动失败/)
})

test('结果时间字段为 Java LocalDateTime 可解析格式', async () => {
    const page = createStubPage()
    const runner = createExecutionRunner({
        config,
        log,
        browserManager: createStubBrowserManager(page),
    })

    const {result} = await runner.run(
        buildMessage([
            {
                stepOrder: 1,
                actionType: 'navigate',
                actionValue: 'https://example.com',
            },
        ]),
    )

    assert.match(
        result.startTime,
        /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}$/,
    )
    assert.match(result.endTime, /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}$/)
    assert.ok(Number.isInteger(result.durationMs))
})

test('敏感变量值在错误信息中脱敏', async () => {
    const page = createStubPage({texts: {'#welcome': 'no match'}})
    const runner = createExecutionRunner({
        config,
        log,
        browserManager: createStubBrowserManager(page),
    })

    const {result} = await runner.run(
        buildMessage([], {
            executionId: 202,
            variables: [{key: 'password', value: 's3cret', secret: true}],
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'assertText',
                    assertValue: '${password}',
                    locatorType: 'css',
                    locatorValue: '#welcome',
                },
            ],
        }),
    )

    assert.equal(result.status, 'failed')
    assert.ok(!result.errorMessage.includes('s3cret'))
    assert.ok(!result.steps[0].errorMessage.includes('s3cret'))
})
