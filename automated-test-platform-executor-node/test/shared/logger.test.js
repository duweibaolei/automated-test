/**
 * 日志器错误计数测试
 * 验证错误条数累计并可通过 errorCount 读取，供心跳负载透出
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createLogger} from '../../src/shared/logger.js'

test('错误日志累计计数, 其他级别不计数', () => {
    const logger = createLogger('test', 'debug')

    logger.info('普通日志')
    logger.warn('告警日志')
    assert.equal(logger.errorCount, 0)

    logger.error('错误一')
    logger.error('错误二')

    assert.equal(logger.errorCount, 2)
})

test('低于输出阈值时错误仍计数', () => {
    const logger = createLogger('test', 'error')

    logger.debug('被过滤的调试日志')
    logger.error('错误')

    assert.equal(logger.errorCount, 1)
})
