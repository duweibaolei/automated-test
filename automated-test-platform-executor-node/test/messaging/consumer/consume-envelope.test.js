/**
 * 消息信封解析测试
 * 验证合法正文按原样返回，非法正文按指定级别记录、拒绝且不重新入队
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {parseEnvelopeBody} from '../../../src/modules/messaging/consumer/consume-envelope.js'

/**
 * 构建记录型日志器
 *
 * @returns {object} 日志器与调用记录
 */
function buildLog() {
    const records = []
    const record = (level) => (message, fields) => {
        records.push({level, message, fields})
    }
    return {
        records,
        log: {
            debug: record('debug'),
            info: record('info'),
            warn: record('warn'),
            error: record('error'),
        },
    }
}

/**
 * 构建消息信封
 *
 * @param {string} body 消息正文
 * @returns {object} 信封与调用记录
 */
function buildEnvelope(body) {
    const calls = {ack: 0, nack: []}
    return {
        calls,
        envelope: {
            body,
            ack() {
                calls.ack += 1
            },
            nack(requeue) {
                calls.nack.push(requeue)
            },
        },
    }
}

test('合法正文解析为对象且不确认消息', () => {
    const {log} = buildLog()
    const {envelope, calls} = buildEnvelope('{"executionId":100}')

    const message = parseEnvelopeBody(envelope, log, {label: '执行指令'})

    assert.deepEqual(message, {executionId: 100})
    assert.equal(calls.ack, 0)
    assert.equal(calls.nack.length, 0)
})

test('非法正文按指定级别记录并拒绝且不重新入队', () => {
    const {log, records} = buildLog()
    const {envelope, calls} = buildEnvelope('not-json')

    const message = parseEnvelopeBody(envelope, log, {
        label: '执行指令',
        level: 'error',
    })

    assert.equal(message, null)
    assert.deepEqual(calls.nack, [false])
    assert.equal(records.length, 1)
    assert.equal(records[0].level, 'error')
    assert.match(records[0].message, /执行指令解析失败/)
    assert.equal(records[0].fields.preview, 'not-json')
})
