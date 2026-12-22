/**
 * 执行上下文夹具测试
 * 基于 v1/v2 消息夹具验证预检和变量解析
 *
 * @Author ByDWL
 */

import {test} from 'node:test'
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {dirname, join} from 'node:path'
import {fileURLToPath} from 'node:url'

import {precheck} from '../../../src/modules/execution/context/validation/precheck.js'

const fixtureDir = join(dirname(fileURLToPath(import.meta.url)), 'fixtures')

/**
 * 读取夹具
 *
 * @param {string} name 文件名
 * @returns {object} 消息
 */
function readFixture(name) {
    return JSON.parse(readFileSync(join(fixtureDir, name), 'utf8'))
}

test('夹具 v2-pass: 相对导航拼接 baseUrl, 变量与断言解析正确', () => {
    const checked = precheck(readFixture('task-execute-v2-pass.json'))

    assert.equal(checked.status, 'passed')
    assert.equal(
        checked.resolvedSteps[0].actionValue,
        'https://staging.example.com/login',
    )
    assert.equal(checked.resolvedSteps[1].actionValue, 'tester')
    assert.equal(checked.resolvedSteps[2].assertValue, '欢迎')
})

test('夹具 v2-missing-base-url: 回 CONTEXT_MISSING 且指明 baseUrl', () => {
    const checked = precheck(
        readFixture('task-execute-v2-missing-base-url.json'),
    )

    assert.equal(checked.status, 'error')
    assert.equal(checked.errorCode, 'CONTEXT_MISSING')
    assert.match(checked.errorMessage, /baseUrl/)
})

test('夹具 v2-missing-variable: 回 CONTEXT_MISSING 且指明 notDispatched', () => {
    const checked = precheck(
        readFixture('task-execute-v2-missing-variable.json'),
    )

    assert.equal(checked.status, 'error')
    assert.equal(checked.errorCode, 'CONTEXT_MISSING')
    assert.match(checked.errorMessage, /notDispatched/)
})

test('夹具 v1-legacy: 依赖上下文的旧消息回 CONTEXT_MISSING', () => {
    const checked = precheck(readFixture('task-execute-v1-legacy.json'))

    assert.equal(checked.status, 'error')
    assert.equal(checked.errorCode, 'CONTEXT_MISSING')
    assert.match(checked.errorMessage, /baseUrl/)
})
