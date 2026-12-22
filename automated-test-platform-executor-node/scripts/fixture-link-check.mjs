#!/usr/bin/env node
/**
 * 夹具链路验证
 * 通过真实 RabbitMQ 把 4 份夹具发到隔离的测试交换机/队列, 由节点的消费-执行-回传链路处理,
 * 校验回传的 ExecutionResultMessage 是否符合契约; 页面用替身, 不访问外网
 *
 * @Author ByDWL
 *
 * 运行: node scripts/fixture-link-check.mjs
 */

import amqp from 'amqplib'
import {readFileSync} from 'node:fs'
import {dirname, join} from 'node:path'
import {fileURLToPath} from 'node:url'

import {createNodeComponents} from '../src/app/assembler.js'
import {loadConfig} from '../src/config/index.js'
import {DEFAULT_EXECUTION_COMMAND_ROUTING_KEY, DEFAULT_EXECUTION_RESULT_ROUTING_KEY,} from '../src/constants/index.js'
import {createLogger} from '../src/shared/logger.js'
import {createStubBrowserManager, createStubPage,} from '../testutils/stub-page.js'

const scriptDir = dirname(fileURLToPath(import.meta.url))
const fixtureDir = join(
    scriptDir,
    '..',
    '..',
    'project-documentation',
    '2026-11-21',
    'td125-execution-context',
    'outputs',
    'fixtures',
)

const TEST_PREFIX = process.env.EXEC_FIXTURE_TEST_PREFIX ?? 'atp.test.execution'
const TEST_EXCHANGE = `${TEST_PREFIX}.exchange`
const TEST_COMMAND_QUEUE = `${TEST_PREFIX}.task.execute`
const TEST_RESULT_QUEUE = `${TEST_PREFIX}.task.result`
const COMMAND_ROUTING_KEY = DEFAULT_EXECUTION_COMMAND_ROUTING_KEY
const RESULT_ROUTING_KEY = DEFAULT_EXECUTION_RESULT_ROUTING_KEY
const RESULT_TIMEOUT_MS = 20000

const log = createLogger('fixture-check', 'warn')

const cases = [
    {
        name: 'v2 正常消息',
        file: 'task-execute-v2-pass.json',
        expect: (result) => {
            const issues = []
            if (result.status !== 'passed') {
                issues.push(
                    `status 期望 passed, 实际 ${result.status} (${result.errorMessage ?? ''})`,
                )
            }
            if (result.steps.length !== 3) {
                issues.push(`步骤数期望 3, 实际 ${result.steps.length}`)
            }
            if (result.steps.some((step) => step.errorMessage)) {
                issues.push(
                    `存在失败步骤: ${JSON.stringify(result.steps.filter((s) => s.errorMessage))}`,
                )
            }
            return issues
        },
    },
    {
        name: 'v2 缺少 baseUrl',
        file: 'task-execute-v2-missing-base-url.json',
        expect: (result) => expectError(result, 'baseUrl'),
    },
    {
        name: 'v2 引用未下发变量',
        file: 'task-execute-v2-missing-variable.json',
        expect: (result) => expectError(result, 'notDispatched'),
    },
    {
        name: 'v1 旧消息依赖上下文',
        file: 'task-execute-v1-legacy.json',
        expect: (result) => expectError(result, 'baseUrl'),
    },
]

/**
 * 校验预检失败结果
 *
 * @param {object} result 执行结果
 * @param {string} expectedText 期望包含的文本
 * @returns {string[]} 问题列表
 */
function expectError(result, expectedText) {
    const issues = []
    if (result.status !== 'error') {
        issues.push(`status 期望 error, 实际 ${result.status}`)
    }
    if (result.failedStep !== null) {
        issues.push(`failedStep 期望 null, 实际 ${result.failedStep}`)
    }
    if (!String(result.errorMessage ?? '').includes('CONTEXT_MISSING')) {
        issues.push(`errorMessage 缺少 CONTEXT_MISSING: ${result.errorMessage}`)
    }
    if (!String(result.errorMessage ?? '').includes(expectedText)) {
        issues.push(
            `errorMessage 未包含 ${expectedText}: ${result.errorMessage}`,
        )
    }
    return issues
}

/**
 * 执行夹具链路验证主流程
 *
 * @returns {Promise<void>} 无返回值
 */
async function main() {
    const baseConfig = loadConfig()
    const config = {
        ...baseConfig,
        rabbitMq: {
            ...baseConfig.rabbitMq,
            exchange: TEST_EXCHANGE,
            commandQueue: TEST_COMMAND_QUEUE,
        },
        node: {
            ...baseConfig.node,
            concurrency: 2,
            heartbeatIntervalMs: 60000,
        },
    }

    const setup = await amqp.connect(config.rabbitMq.url)
    const setupChannel = await setup.createChannel()
    await setupChannel.assertExchange(TEST_EXCHANGE, 'topic', {durable: true})
    await setupChannel.assertQueue(TEST_RESULT_QUEUE, {durable: true})
    await setupChannel.bindQueue(
        TEST_RESULT_QUEUE,
        TEST_EXCHANGE,
        RESULT_ROUTING_KEY,
    )

    const page = createStubPage({texts: {'#welcome': '欢迎'}})
    const stubBrowserManager = createStubBrowserManager(page)
    const {broker, semaphore, consumer} = createNodeComponents({
        config: {
            ...config,
            artifact: {...config.artifact, enabled: false},
            log: {...config.log, publishEnabled: false},
        },
        log,
        browserManager: stubBrowserManager,
    })

    const results = new Map()
    let resolveAll
    const allReceived = new Promise((resolve) => {
        resolveAll = resolve
    })

    await setupChannel.consume(
        TEST_RESULT_QUEUE,
        (message) => {
            if (!message) {
                return
            }
            const result = JSON.parse(message.content.toString('utf8'))
            results.set(result.executionId, result)
            setupChannel.ack(message)
            if (results.size >= cases.length) {
                resolveAll()
            }
        },
        {noAck: false},
    )

    await broker.connect()
    await broker.subscribe({
        queue: config.rabbitMq.commandQueue,
        label: '执行指令',
        handler: consumer.handle,
    })

    for (const testCase of cases) {
        const message = JSON.parse(
            readFileSync(join(fixtureDir, testCase.file), 'utf8'),
        )
        setupChannel.publish(
            TEST_EXCHANGE,
            COMMAND_ROUTING_KEY,
            Buffer.from(JSON.stringify(message), 'utf8'),
            {persistent: true, contentType: 'application/json'},
        )
        console.log(
            `已投递 ${testCase.file} (executionId=${message.executionId})`,
        )
    }

    await Promise.race([
        allReceived,
        new Promise((resolve) => setTimeout(resolve, RESULT_TIMEOUT_MS)),
    ])

    let failed = 0
    for (const testCase of cases) {
        const message = JSON.parse(
            readFileSync(join(fixtureDir, testCase.file), 'utf8'),
        )
        const result = results.get(message.executionId)
        if (!result) {
            failed += 1
            console.log(
                `FAIL ${testCase.name}: ${RESULT_TIMEOUT_MS}ms 内未收到 executionId=${message.executionId} 的结果`,
            )
            continue
        }
        const issues = testCase.expect(result)
        if (issues.length) {
            failed += 1
            console.log(`FAIL ${testCase.name}`)
            for (const issue of issues) {
                console.log(`  - ${issue}`)
            }
        } else {
            console.log(
                `PASS ${testCase.name}: status=${result.status}` +
                ` steps=${result.steps.length} failedStep=${result.failedStep}` +
                (result.errorMessage
                    ? ` error=${result.errorMessage}`
                    : ''),
            )
        }
    }

    /* 验证变量解析结果已送达页面替身 */
    const fillCall = page.calls.find((call) => call.op === 'fill')
    if (!fillCall || fillCall.value !== 'tester') {
        failed += 1
        console.log(
            `FAIL 变量解析: 页面 fill 期望 tester, 实际 ${JSON.stringify(fillCall?.value)}`,
        )
    } else {
        console.log('PASS 变量解析: 页面 fill 收到 tester')
    }
    const gotoCall = page.calls.find((call) => call.op === 'goto')
    if (!gotoCall || gotoCall.url !== 'https://staging.example.com/login') {
        failed += 1
        console.log(
            `FAIL 相对导航: 期望 https://staging.example.com/login, 实际 ${JSON.stringify(gotoCall?.url)}`,
        )
    } else {
        console.log('PASS 相对导航: 已拼接 baseUrl')
    }

    /* 先停止消费并等待执行中的用例结束, 再关闭连接, 避免中断 ACK */
    await broker.stopConsume()
    const drained = await semaphore.drain(10000)
    if (!drained) {
        console.log(`WARN 仍有 ${semaphore.inFlight} 条指令未处理完`)
    }
    await broker.close()
    await setupChannel.deleteQueue(TEST_RESULT_QUEUE)
    await setupChannel.deleteQueue(TEST_COMMAND_QUEUE)
    await setupChannel.deleteExchange(TEST_EXCHANGE)
    await setupChannel.close()
    await setup.close()

    console.log(`\n${cases.length + 2 - failed}/${cases.length + 2} 项通过`)
    process.exit(failed === 0 ? 0 : 1)
}

main().catch((error) => {
    console.error('夹具链路验证异常', error)
    process.exit(1)
})
