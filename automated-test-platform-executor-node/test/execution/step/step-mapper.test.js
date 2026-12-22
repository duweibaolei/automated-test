/**
 * 执行步骤映射测试
 * 覆盖动作、断言、定位策略和不支持步骤的转换
 *
 * @Author ByDWL
 */

import {test} from 'node:test'
import assert from 'node:assert/strict'

import {
    buildBackupLocatorSpec,
    buildLocatorSpec,
    hasLocator,
    mapStep,
    normalizeAssertType,
    supportedActionTypes,
} from '../../../src/modules/execution/step/mapping/step-mapper.js'
import {toSelector} from '../../../src/modules/execution/step/action/locator-selector.js'

test('导航动作映射：保留解析后地址与缺省超时', () => {
    const mapped = mapStep(
        {
            stepOrder: 1,
            actionType: 'navigate',
            actionValue: 'https://a.com/login',
        },
        {defaultStepTimeoutMs: 15000},
    )
    assert.equal(mapped.kind, 'navigate')
    assert.equal(mapped.url, 'https://a.com/login')
    assert.equal(mapped.timeout, 15000)
})

test('步骤等待超时优先于缺省超时', () => {
    const mapped = mapStep({
        stepOrder: 1,
        actionType: 'click',
        waitTimeout: 1200,
        locatorType: 'css',
        locatorValue: '#a',
    })
    assert.equal(mapped.timeout, 1200)
})

test('点击与输入动作映射并携带定位', () => {
    const click = mapStep({
        stepOrder: 1,
        actionType: 'click',
        locatorType: 'css',
        locatorValue: '#btn',
    })
    assert.equal(click.kind, 'action')
    assert.equal(click.action, 'click')
    assert.deepEqual(click.locator, {
        type: 'css',
        value: '#btn',
        source: 'primary',
    })

    const fill = mapStep({
        stepOrder: 2,
        actionType: 'fill',
        actionValue: 'tester',
        locatorType: 'id',
        locatorValue: 'username',
    })
    assert.equal(fill.action, 'fill')
    assert.equal(fill.value, 'tester')
})

test('缺少定位的动作映射为不支持', () => {
    const mapped = mapStep({stepOrder: 1, actionType: 'click'})
    assert.equal(mapped.kind, 'unsupported')
    assert.match(mapped.reason, /缺少元素定位/)
})

test('未知动作类型映射为不支持', () => {
    const mapped = mapStep({stepOrder: 1, actionType: 'teleport'})
    assert.equal(mapped.kind, 'unsupported')
    assert.match(mapped.reason, /不支持的动作类型/)
})

test('断言映射：assert 与 assertType 字段及 assertText 动作别名', () => {
    const viaAssert = mapStep({
        stepOrder: 1,
        actionType: 'assert',
        assertType: 'text_match',
        assertValue: '欢迎',
        locatorType: 'css',
        locatorValue: '#welcome',
    })
    assert.equal(viaAssert.kind, 'assert')
    assert.equal(viaAssert.assertType, 'text_match')
    assert.equal(viaAssert.expected, '欢迎')

    const viaAlias = mapStep({
        stepOrder: 2,
        actionType: 'assertText',
        assertType: 'text',
        assertValue: '欢迎',
        locatorType: 'css',
        locatorValue: '#welcome',
    })
    assert.equal(viaAlias.assertType, 'text_match')
})

test('地址包含断言无需元素定位', () => {
    const mapped = mapStep({
        stepOrder: 1,
        actionType: 'assert',
        assertType: 'url_contains',
        assertValue: '/home',
    })
    assert.equal(mapped.kind, 'assert')
    assert.equal(mapped.locator, null)
})

test('语义断言缺少定位时映射为不支持', () => {
    const mapped = mapStep({
        stepOrder: 1,
        actionType: 'assert',
        assertType: 'visible',
    })
    assert.equal(mapped.kind, 'unsupported')
    assert.match(mapped.reason, /缺少元素定位/)
})

test('断言缺少类型时映射为不支持', () => {
    const mapped = mapStep({
        stepOrder: 1,
        actionType: 'assert',
        locatorType: 'css',
        locatorValue: '#a',
    })
    assert.equal(mapped.kind, 'unsupported')
    assert.match(mapped.reason, /断言类型缺失/)
})

test('断言类型归一化处理别名', () => {
    assert.equal(normalizeAssertType('text'), 'text_match')
    assert.equal(normalizeAssertType('valueContains'), 'value_contains')
    assert.equal(normalizeAssertType('visible'), 'visible')
    assert.equal(normalizeAssertType(''), null)
    assert.equal(normalizeAssertType(null), null)
})

test('定位选择器转换覆盖各类定位方式', () => {
    assert.equal(toSelector({type: 'css', value: '#a'}), '#a')
    assert.equal(toSelector({type: 'xpath', value: '//div'}), 'xpath=//div')
    assert.equal(toSelector({type: 'id', value: 'user'}), '[id="user"]')
    assert.equal(
        toSelector({type: 'data-testid', value: 'row'}),
        '[data-testid="row"]',
    )
    assert.equal(toSelector({type: 'name', value: 'email'}), '[name="email"]')
    assert.equal(toSelector({type: 'text', value: '登录'}), 'text=登录')
    assert.equal(toSelector({type: 'unknown', value: '.x'}), '.x')
})

test('是否存在定位与备份定位转换', () => {
    assert.equal(hasLocator({locatorType: 'css', locatorValue: '#a'}), true)
    assert.equal(hasLocator({locatorType: 'css'}), false)
    assert.deepEqual(
        buildBackupLocatorSpec({
            backupLocatorType: 'xpath',
            backupLocatorValue: '//a',
        }),
        {type: 'xpath', value: '//a', source: 'backup'},
    )
    assert.equal(buildBackupLocatorSpec({}), null)
    assert.deepEqual(
        buildLocatorSpec({locatorType: 'css', locatorValue: '#a'}),
        {type: 'css', value: '#a', source: 'primary'},
    )
})

test('支持的动作类型覆盖平台字典', () => {
    const types = supportedActionTypes()
    for (const expected of [
        'navigate',
        'click',
        'fill',
        'select',
        'waitFor',
        'hover',
        'scroll',
        'assert',
        'login',
    ]) {
        assert.ok(types.includes(expected), `缺少动作类型 ${expected}`)
    }
})

test('登录动作映射为登录类别且不要求元素定位', () => {
    const mapped = mapStep({
        stepOrder: 1,
        actionType: 'login',
    })
    assert.equal(mapped.kind, 'login')
    assert.equal(mapped.actionType, 'login')
})
