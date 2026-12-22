/**
 * 敏感变量解密测试
 * 覆盖密文格式、密钥校验和变量表自动解密
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'
import crypto from 'node:crypto'

import {decryptIfNeeded, isEncrypted,} from '../../../src/modules/execution/context/variables/secret-cipher.js'
import {precheck} from '../../../src/modules/execution/context/validation/precheck.js'
import {maskStepResult} from '../../../src/modules/execution/context/variables/secret-masker.js'
import {
    buildExecutionContext,
    buildVariableTable,
} from '../../../src/modules/execution/context/variables/variable-table.js'

const KEY = Buffer.alloc(32).toString('base64')
process.env.ATP_ENV_VAR_KEY = KEY

/**
 * 生成与服务端一致格式的 v1 密文
 *
 * @param {string} plaintext 明文
 * @param {string} keyRaw Base64 密钥
 * @returns {string} 带前缀密文
 */
function encrypt(plaintext, keyRaw = KEY) {
    const key = Buffer.from(keyRaw, 'base64')
    const iv = crypto.randomBytes(12)
    const cipher = crypto.createCipheriv(`aes-${key.length * 8}-gcm`, key, iv)
    const encrypted = Buffer.concat([
        cipher.update(plaintext, 'utf8'),
        cipher.final(),
    ])
    return `v1:${Buffer.concat([iv, encrypted, cipher.getAuthTag()]).toString('base64')}`
}

test('明文原样返回', () => {
    assert.equal(isEncrypted('plain'), false)
    assert.equal(decryptIfNeeded('plain', KEY), 'plain')
})

test('v1: 密文可解密还原', () => {
    const ciphertext = encrypt('p@ssw0rd')
    assert.equal(isEncrypted(ciphertext), true)
    assert.equal(decryptIfNeeded(ciphertext, KEY), 'p@ssw0rd')
})

test('密文缺少密钥时抛错', () => {
    const ciphertext = encrypt('p@ssw0rd')
    assert.throws(() => decryptIfNeeded(ciphertext, ''), /ATP_ENV_VAR_KEY/)
})

test('变量表构建时自动解密敏感变量', () => {
    const message = {
        variables: [
            {key: 'username', value: 'tester', secret: false},
            {key: 'password', value: encrypt('p@ssw0rd'), secret: true},
        ],
        caseData: {},
    }

    const table = buildVariableTable(message)

    assert.equal(table.get('username'), 'tester')
    assert.equal(table.get('password'), 'p@ssw0rd')
})

test('变量上下文一次构建同时返回变量表与敏感键', () => {
    const message = {
        variables: [
            {key: 'username', value: 'tester', secret: false},
            {key: 'password', value: encrypt('p@ssw0rd'), secret: true},
        ],
        caseData: {env: 'staging'},
    }

    const context = buildExecutionContext(message)

    assert.equal(context.values.get('password'), 'p@ssw0rd')
    assert.equal(context.values.get('env'), 'staging')
    assert.deepEqual([...context.secretKeys], ['password'])
})

test('预检成功时返回执行可复用的变量上下文', () => {
    const checked = precheck({
        executionId: 100,
        schemaVersion: 2,
        baseUrl: 'https://staging.example.com',
        variables: [
            {key: 'username', value: 'tester', secret: false},
            {key: 'password', value: encrypt('p@ssw0rd'), secret: true},
        ],
        caseData: {},
        steps: [
            {
                stepOrder: 1,
                actionType: 'fill',
                actionValue: '${username}',
                locatorType: 'css',
                locatorValue: '#username',
            },
        ],
    })

    assert.equal(checked.status, 'passed')
    assert.equal(checked.variables.values.get('password'), 'p@ssw0rd')
    assert.equal(checked.variables.secretKeys.has('password'), true)
})

test('步骤结果按调用方口径脱敏错误信息与实际值', () => {
    const values = new Map([['password', 'p@ssw0rd']])
    const secretKeys = new Set(['password'])

    const ordinary = maskStepResult(
        {errorMessage: '输入 p@ssw0rd 失败', actualValue: 'p@ssw0rd'},
        values,
        secretKeys,
        {includeActualValue: true},
    )
    const debug = maskStepResult(
        {errorMessage: '输入 p@ssw0rd 失败', actualValue: 'p@ssw0rd'},
        values,
        secretKeys,
        {includeActualValue: false},
    )

    assert.equal(ordinary.errorMessage, '输入 *** 失败')
    assert.equal(ordinary.actualValue, '***')
    assert.equal(debug.errorMessage, '输入 *** 失败')
    assert.equal(debug.actualValue, 'p@ssw0rd')
})
