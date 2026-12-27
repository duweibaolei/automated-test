/**
 * 日志配置测试
 * 验证输出目标、文件路径与轮转上限的默认值与覆盖值
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {loadLogConfig} from '../../src/config/sections/execution/log-config.js'

test('日志配置默认输出到 stdout', () => {
    const config = loadLogConfig({})

    assert.equal(config.level, 'info')
    assert.equal(config.target, 'stdout')
    assert.equal(config.filePath, 'logs/executor-node.log')
    assert.equal(config.maxBytes, 10485760)
})

test('日志输出目标与文件参数可覆盖', () => {
    const config = loadLogConfig({
        EXEC_LOG_LEVEL: 'debug',
        EXEC_LOG_TARGET: 'both',
        EXEC_LOG_FILE: '/var/log/atp/node.log',
        EXEC_LOG_MAX_BYTES: '2048',
    })

    assert.equal(config.level, 'debug')
    assert.equal(config.target, 'both')
    assert.equal(config.filePath, '/var/log/atp/node.log')
    assert.equal(config.maxBytes, 2048)
})

test('未知输出目标回落 stdout', () => {
    const config = loadLogConfig({EXEC_LOG_TARGET: 'syslog'})

    assert.equal(config.target, 'stdout')
})
