#!/usr/bin/env node
/**
 * 真实浏览器冒烟
 * 启动本地静态页面, 用 headless Chromium 跑完整执行链路: 导航 -> 输入 -> 点击 -> 断言;
 * 同时验证单步失败不中断后续步骤
 *
 * @Author ByDWL
 *
 * 运行: node scripts/browser-smoke.mjs
 */

import http from 'node:http'

import {createNodeComponents} from '../src/app/assembler.js'
import {loadConfig} from '../src/config/index.js'
import {createLogger} from '../src/shared/logger.js'

const log = createLogger('browser-smoke', 'warn')

const PAGE_HTML = `<!doctype html>
<html lang="zh-CN">
<head><meta charset="utf-8"><title>smoke</title></head>
<body>
  <input id="username" />
  <button id="submit">登录</button>
  <div id="welcome"></div>
  <script>
    document.getElementById('submit').addEventListener('click', () => {
      document.getElementById('welcome').textContent =
        '欢迎 ' + document.getElementById('username').value;
    });
  </script>
</body>
</html>`

/**
 * 启动本地页面服务
 *
 * @returns {Promise<{url: string, close: Function}>} 服务信息
 */
async function startServer() {
    const server = http.createServer((request, response) => {
        response.writeHead(200, {'Content-Type': 'text/html; charset=utf-8'})
        response.end(PAGE_HTML)
    })
    await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve))
    const {port} = server.address()
    return {
        url: `http://127.0.0.1:${port}`,
        close: () => new Promise((resolve) => server.close(resolve)),
    }
}

/**
 * 执行浏览器冒烟主流程
 *
 * @returns {Promise<void>} 无返回值
 */
async function main() {
    const baseConfig = loadConfig()
    const config = {
        ...baseConfig,
        browser: {
            ...baseConfig.browser,
            headless: true,
            defaultStepTimeoutMs: 5000,
        },
        node: {...baseConfig.node, concurrency: 1},
    }

    const server = await startServer()
    const browserConfig = {
        ...config,
        browser: {...config.browser, headless: true, idleTimeoutMs: 60000},
        artifact: {...config.artifact, enabled: false},
        log: {...config.log, publishEnabled: false},
    }
    const {browserManager, runner} = createNodeComponents({
        config: browserConfig,
        log,
    })
    browserManager.startIdleReclaim()

    const issues = []
    try {
        const passMessage = {
            taskId: 1,
            executionId: 900,
            caseNo: 'SMOKE-1',
            caseName: '本地登录冒烟',
            schemaVersion: 2,
            baseUrl: server.url,
            browserType: 'chromium',
            retryIndex: 0,
            variables: [{key: 'account', value: 'tester'}],
            caseData: {},
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'navigate',
                    actionValue: '/',
                    waitTimeout: 10000,
                    locatorType: 'css',
                    locatorValue: 'body',
                },
                {
                    stepOrder: 2,
                    actionType: 'fill',
                    actionValue: '${account}',
                    waitTimeout: 5000,
                    locatorType: 'css',
                    locatorValue: '#username',
                },
                {
                    stepOrder: 3,
                    actionType: 'click',
                    waitTimeout: 5000,
                    locatorType: 'css',
                    locatorValue: '#submit',
                },
                {
                    stepOrder: 4,
                    actionType: 'assertText',
                    assertType: 'text',
                    assertValue: '欢迎 tester',
                    waitTimeout: 5000,
                    locatorType: 'css',
                    locatorValue: '#welcome',
                },
            ],
        }
        const passResult = (await runner.run(passMessage)).result
        if (passResult.status !== 'passed') {
            issues.push(
                `冒烟用例期望 passed, 实际 ${passResult.status} (${passResult.errorMessage})`,
            )
        }
        if (
            passResult.steps.length !== 4 ||
            passResult.steps.some((step) => step.errorMessage)
        ) {
            issues.push(`冒烟步骤异常: ${JSON.stringify(passResult.steps)}`)
        }
        console.log(
            `pass 用例: status=${passResult.status} steps=${passResult.steps.length}` +
            ` durationMs=${passResult.durationMs}`,
        )

        const failMessage = {
            ...passMessage,
            executionId: 901,
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'navigate',
                    actionValue: '/',
                    waitTimeout: 10000,
                },
                {
                    stepOrder: 2,
                    actionType: 'assertText',
                    assertType: 'text',
                    assertValue: '不会出现的文案',
                    waitTimeout: 2000,
                    locatorType: 'css',
                    locatorValue: '#welcome',
                },
                {
                    stepOrder: 3,
                    actionType: 'fill',
                    actionValue: 'still-runs',
                    waitTimeout: 5000,
                    locatorType: 'css',
                    locatorValue: '#username',
                },
            ],
        }
        const failResult = (await runner.run(failMessage)).result
        if (failResult.status !== 'failed') {
            issues.push(`失败用例期望 failed, 实际 ${failResult.status}`)
        }
        if (failResult.failedStep !== 2) {
            issues.push(
                `失败用例 failedStep 期望 2, 实际 ${failResult.failedStep}`,
            )
        }
        if (failResult.steps.length !== 3) {
            issues.push(
                `失败用例期望记录 3 步, 实际 ${failResult.steps.length}`,
            )
        }
        if (failResult.steps[2]?.errorMessage) {
            issues.push(
                `失败后续步骤应继续执行, 实际报错: ${failResult.steps[2].errorMessage}`,
            )
        }
        console.log(
            `fail 用例: status=${failResult.status} failedStep=${failResult.failedStep}` +
            ` steps=${failResult.steps.length} error=${failResult.errorMessage}`,
        )
    } finally {
        await browserManager.closeAll()
        await server.close()
    }

    if (issues.length) {
        for (const issue of issues) {
            console.log(`FAIL ${issue}`)
        }
        process.exit(1)
    }
    console.log('\n真实浏览器冒烟通过')
}

main().catch((error) => {
    console.error('浏览器冒烟异常', error)
    process.exit(1)
})
