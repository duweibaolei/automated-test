/**
 * 执行上下文变量与地址解析测试
 * 覆盖变量表、占位符、URL 拼接和敏感值脱敏
 *
 * @Author ByDWL
 */

import {test} from 'node:test'
import assert from 'node:assert/strict'

import {
    buildVariableTable,
    collectSecretKeys,
} from '../../../src/modules/execution/context/variables/variable-table.js'
import {maskSecrets} from '../../../src/modules/execution/context/variables/secret-masker.js'
import {
    extractPlaceholders,
    needsBaseUrl,
    resolveActionValue,
    resolveText,
} from '../../../src/modules/execution/context/variables/variable-resolver.js'
import {isAbsoluteUrl, joinUrl,} from '../../../src/modules/execution/shared/url.js'

test('构建变量表：变量列表打底，用例数据覆盖', () => {
    const values = buildVariableTable({
        variables: [
            {key: 'a', value: '1'},
            {key: 'b', value: '2'},
        ],
        caseData: {b: '3', c: '4'},
    })

    assert.equal(values.get('a'), '1')
    assert.equal(values.get('b'), '3')
    assert.equal(values.get('c'), '4')
})

test('构建变量表：undefined 归一为 null，空来源返回空表', () => {
    const values = buildVariableTable({
        variables: [{key: 'a'}],
        caseData: {b: undefined},
    })
    assert.equal(values.get('a'), null)
    assert.equal(values.get('b'), null)
    assert.equal(buildVariableTable(null).size, 0)
})

test('只收集 secret=true 的敏感变量键', () => {
    const keys = collectSecretKeys({
        variables: [
            {key: 'password', value: 'x', secret: true},
            {key: 'user', value: 'y'},
        ],
    })
    assert.deepEqual([...keys], ['password'])
})

test('提取全部占位符键，非字符串返回空数组', () => {
    assert.deepEqual(extractPlaceholders('${a}-${b.c}'), ['a', 'b.c'])
    assert.deepEqual(extractPlaceholders(null), [])
    assert.deepEqual(extractPlaceholders(123), [])
})

test('文本解析替换已有键，缺失键保留原样且不清空', () => {
    const values = new Map([
        ['a', 'A'],
        ['n', null],
    ])
    assert.equal(resolveText('x-${a}-y', values), 'x-A-y')
    assert.equal(resolveText('${missing}', values), '${missing}')
    assert.equal(resolveText('${n}', values), '${n}')
    assert.equal(resolveText(null, values), null)
})

test('绝对地址识别与是否需要基础地址的判定', () => {
    assert.equal(isAbsoluteUrl('https://a.com/x'), true)
    assert.equal(isAbsoluteUrl('HTTP://a.com'), true)
    assert.equal(isAbsoluteUrl('/login'), false)
    assert.equal(
        needsBaseUrl({actionType: 'navigate', actionValue: '/login'}),
        true,
    )
    assert.equal(
        needsBaseUrl({actionType: 'navigate', actionValue: 'https://a.com'}),
        false,
    )
    assert.equal(
        needsBaseUrl({actionType: 'fill', actionValue: '/login'}),
        false,
    )
})

test('地址拼接处理多余斜杠与空路径', () => {
    assert.equal(joinUrl('https://a.com/', '/login'), 'https://a.com/login')
    assert.equal(joinUrl('https://a.com', 'login'), 'https://a.com/login')
    assert.equal(joinUrl('https://a.com/base', ''), 'https://a.com/base')
})

test('动作值解析仅对相对导航拼接基础地址', () => {
    const values = new Map([['path', '/login']])
    assert.equal(
        resolveActionValue(
            {actionType: 'navigate', actionValue: '${path}'},
            'https://a.com',
            values,
        ),
        'https://a.com/login',
    )
    assert.equal(
        resolveActionValue(
            {actionType: 'navigate', actionValue: 'https://b.com/x'},
            'https://a.com',
            values,
        ),
        'https://b.com/x',
    )
    assert.equal(
        resolveActionValue(
            {actionType: 'fill', actionValue: '/login'},
            'https://a.com',
            values,
        ),
        '/login',
    )
})

test('敏感值脱敏替换，忽略空值', () => {
    const values = new Map([
        ['password', 's3cret'],
        ['empty', ''],
    ])
    const masked = maskSecrets(
        'token=s3cret&other=1',
        values,
        new Set(['password', 'empty']),
    )
    assert.equal(masked, 'token=***&other=1')
    assert.equal(maskSecrets(null, values, new Set(['password'])), null)
})
