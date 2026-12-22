/**
 * 执行上下文预检测试
 * 覆盖协议版本、baseUrl、变量和前置条件校验
 *
 * @Author ByDWL
 */

import {test} from 'node:test'
import assert from 'node:assert/strict'

import {precheck, readSchemaVersion,} from '../../../src/modules/execution/context/validation/precheck.js'
import {PRECHECK_ERROR_CODE} from '../../../src/constants/index.js'

/**
 * 构造最小 v2 消息
 *
 * @param {object} [overrides] 覆盖字段
 * @returns {object} 执行指令消息
 */
function buildMessage(overrides = {}) {
    return {
        taskId: 1,
        executionId: 100,
        caseNo: 'TC-0001',
        schemaVersion: 2,
        baseUrl: 'https://staging.example.com',
        variables: [{key: 'username', value: 'tester'}],
        caseData: {},
        steps: [],
        ...overrides,
    }
}

test('协议版本 2 的正常消息：相对导航、变量、断言全部解析', () => {
    const checked = precheck(
        buildMessage({
            caseData: {welcome: '欢迎'},
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'navigate',
                    actionValue: '/login',
                    locatorType: 'css',
                    locatorValue: 'body',
                },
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
                    assertType: 'text',
                    assertValue: '${welcome}',
                    locatorType: 'css',
                    locatorValue: '#welcome',
                },
            ],
        }),
    )

    assert.equal(checked.status, 'passed')
    assert.equal(
        checked.resolvedSteps[0].actionValue,
        'https://staging.example.com/login',
    )
    assert.equal(checked.resolvedSteps[1].actionValue, 'tester')
    assert.equal(checked.resolvedSteps[2].assertValue, '欢迎')
})

test('P1：schemaVersion 高于节点支持版本时直接拒绝', () => {
    const checked = precheck(buildMessage({schemaVersion: 3}))

    assert.equal(checked.status, 'error')
    assert.equal(
        checked.errorCode,
        PRECHECK_ERROR_CODE.UNSUPPORTED_SCHEMA_VERSION,
    )
    assert.match(checked.errorMessage, /schemaVersion=3/)
})

test('P2：协议版本 2 消息缺少基础地址或为空白时必须返回异常', () => {
    for (const baseUrl of [undefined, '', '   ']) {
        const checked = precheck(buildMessage({baseUrl}))
        assert.equal(checked.status, 'error')
        assert.equal(checked.errorCode, PRECHECK_ERROR_CODE.CONTEXT_MISSING)
        assert.match(checked.errorMessage, /baseUrl/)
    }
})

test('P3：引用未下发变量时必须返回异常并列出键名', () => {
    const checked = precheck(
        buildMessage({
            steps: [
                {
                    stepOrder: 2,
                    actionType: 'fill',
                    actionValue: '${notDispatched}',
                    locatorType: 'css',
                    locatorValue: '#token',
                },
            ],
        }),
    )

    assert.equal(checked.status, 'error')
    assert.equal(checked.errorCode, PRECHECK_ERROR_CODE.CONTEXT_MISSING)
    assert.match(checked.errorMessage, /notDispatched/)
    assert.deepEqual(checked.details.missingVariables, ['notDispatched'])
})

test('P4：变量存在但值为 null 时必须返回异常', () => {
    const checked = precheck(
        buildMessage({
            variables: [{key: 'token', value: null}],
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'fill',
                    actionValue: '${token}',
                    locatorType: 'css',
                    locatorValue: '#token',
                },
            ],
        }),
    )

    assert.equal(checked.status, 'error')
    assert.equal(checked.errorCode, PRECHECK_ERROR_CODE.CONTEXT_MISSING)
    assert.match(checked.errorMessage, /token/)
    assert.deepEqual(checked.details.nullVariables, ['token'])
})

test('P5：协议版本 1 旧消息的相对导航缺少基础地址时必须返回异常', () => {
    const checked = precheck({
        taskId: 1,
        executionId: 103,
        schemaVersion: 1,
        steps: [
            {
                stepOrder: 1,
                actionType: 'navigate',
                actionValue: '/login',
                locatorType: 'css',
                locatorValue: 'body',
            },
        ],
    })

    assert.equal(checked.status, 'error')
    assert.equal(checked.errorCode, PRECHECK_ERROR_CODE.CONTEXT_MISSING)
    assert.match(checked.errorMessage, /baseUrl/)
})

test('v1 旧消息使用绝对地址且不依赖上下文可执行', () => {
    const checked = precheck({
        taskId: 1,
        executionId: 104,
        schemaVersion: 1,
        steps: [
            {
                stepOrder: 1,
                actionType: 'navigate',
                actionValue: 'https://example.com/login',
            },
        ],
    })

    assert.equal(checked.status, 'passed')
    assert.equal(
        checked.resolvedSteps[0].actionValue,
        'https://example.com/login',
    )
})

test('用例数据覆盖变量列表中的同名键', () => {
    const checked = precheck(
        buildMessage({
            variables: [{key: 'username', value: 'envUser'}],
            caseData: {username: 'dataUser'},
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'fill',
                    actionValue: '${username}',
                    locatorType: 'css',
                    locatorValue: '#username',
                },
            ],
        }),
    )

    assert.equal(checked.status, 'passed')
    assert.equal(checked.resolvedSteps[0].actionValue, 'dataUser')
})

test('上下文告警非空时不阻断执行', () => {
    const checked = precheck(
        buildMessage({
            contextWarnings: ['case_env_fallback', 'data_set_missing'],
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'click',
                    locatorType: 'css',
                    locatorValue: 'body',
                },
            ],
        }),
    )

    assert.equal(checked.status, 'passed')
    assert.deepEqual(checked.contexts.contextWarnings, [
        'case_env_fallback',
        'data_set_missing',
    ])
})

test('前置条件仅作为上下文，不进入步骤列表', () => {
    const checked = precheck(
        buildMessage({
            preCondition: '先清空购物车',
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'click',
                    locatorType: 'css',
                    locatorValue: 'body',
                },
            ],
        }),
    )

    assert.equal(checked.contexts.preCondition, '先清空购物车')
    assert.equal(checked.resolvedSteps.length, 1)
})

test('断言值中的占位符同样参与缺失检查', () => {
    const checked = precheck(
        buildMessage({
            steps: [
                {
                    stepOrder: 1,
                    actionType: 'assertText',
                    assertValue: '${missingWelcome}',
                    locatorType: 'css',
                    locatorValue: '#welcome',
                },
            ],
        }),
    )

    assert.equal(checked.status, 'error')
    assert.deepEqual(checked.details.missingVariables, ['missingWelcome'])
})

test('schemaVersion 缺失按 1 处理', () => {
    assert.equal(readSchemaVersion({}), 1)
    assert.equal(readSchemaVersion({schemaVersion: null}), 1)
    assert.equal(readSchemaVersion({schemaVersion: 2}), 2)
})

test('maxSchemaVersion 可提升节点支持上限', () => {
    const checked = precheck(buildMessage({schemaVersion: 3}), {
        maxSchemaVersion: 3,
    })
    assert.equal(checked.status, 'passed')
})
