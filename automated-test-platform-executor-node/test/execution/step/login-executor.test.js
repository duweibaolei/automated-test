/**
 * 登录动作执行器测试
 * 覆盖按字典登录配置调用登录接口、令牌提取与写入浏览器本地存储
 *
 * @Author ByDWL
 */

import {test} from 'node:test'
import assert from 'node:assert/strict'
import http from 'node:http'

import {createLoginExecutor} from '../../../src/modules/execution/step/login/login-executor.js'

function buildLoginConfig() {
    return {
        loginPath: '/api/login',
        method: 'POST',
        contentType: 'application/json',
        requestFields: {
            email: '{username}',
            employeeId: '{username}',
            password: '{password}',
        },
        tokenHeader: 'Authorization',
        tokenPrefix: 'Bearer ',
        tokenJsonPath: 'data.token',
        frontendTokenStorageKey: 'token',
        testUser: {
            username: 'admin@example.com',
            password: '123456',
            role: 'admin',
            displayName: '系统管理员',
        },
    }
}

function createServer(responseBody) {
    const captured = {body: null, path: null}
    const server = http.createServer((request, response) => {
        let raw = ''
        request.on('data', (chunk) => {
            raw += chunk
        })
        request.on('end', () => {
            captured.body = JSON.parse(raw)
            captured.path = request.url
            response.writeHead(200, {'Content-Type': 'application/json'})
            response.end(JSON.stringify(responseBody))
        })
    })
    return {server, captured}
}

function listen(server) {
    return new Promise((resolve) => {
        server.listen(0, '127.0.0.1', () => resolve(server.address().port))
    })
}

function createPage() {
    const scripts = []
    return {
        scripts,
        async addInitScript(script, arg) {
            scripts.push({script, arg})
        },
    }
}

test('登录执行器按请求模板调用接口并注入本地存储令牌', async () => {
    const {server, captured} = createServer({code: 200, data: {token: 'token-abc'}})
    const port = await listen(server)
    // 这里故意把令牌放在 data.token，验证 tokenJsonPath 由配置驱动
    const page = createPage()
    const log = {
        info() {
        }
    }
    try {
        const executor = createLoginExecutor({
            page,
            log,
            loginConfig: buildLoginConfig(),
            baseUrl: `http://127.0.0.1:${port}`,
        })
        await executor.execute()

        assert.equal(captured.path, '/api/login')
        assert.deepEqual(captured.body, {
            email: 'admin@example.com',
            employeeId: 'admin@example.com',
            password: '123456',
        })
        assert.equal(page.scripts.length, 1)
        assert.deepEqual(page.scripts[0].arg, {key: 'token', value: 'token-abc'})
    } finally {
        await new Promise((resolve) => server.close(resolve))
    }
})

test('登录执行器缺少配置时返回明确错误且不请求接口', async () => {
    const page = createPage()
    const executor = createLoginExecutor({
        page,
        log: {
            info() {
            }
        },
        loginConfig: null,
        baseUrl: 'http://127.0.0.1:1',
    })
    await assert.rejects(() => executor.execute(), /登录失败：执行指令未下发登录配置/)
})
