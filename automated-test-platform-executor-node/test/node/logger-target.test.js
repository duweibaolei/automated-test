/**
 * 日志器输出目标测试
 * 验证 stdout、文件与双目标输出，文件按大小轮转，写入失败不影响调用方
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'
import {existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync} from 'node:fs'
import {tmpdir} from 'node:os'
import {join} from 'node:path'

import {createLogger} from '../../src/shared/logger.js'

/**
 * 创建临时日志目录
 *
 * @returns {string} 目录绝对路径
 */
function createTempDir() {
    return mkdtempSync(join(tmpdir(), 'atp-log-'))
}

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

test('stdout 目标不创建日志文件', () => {
    const dir = createTempDir()
    const filePath = join(dir, 'node.log')
    try {
        const logger = createLogger('test', 'debug', {
            target: 'stdout',
            filePath,
        })

        logger.info('仅控制台')

        assert.equal(existsSync(filePath), false)
    } finally {
        rmSync(dir, {recursive: true, force: true})
    }
})

test('file 目标写入文件并按大小轮转', () => {
    const dir = createTempDir()
    const filePath = join(dir, 'node.log')
    try {
        const logger = createLogger('test', 'debug', {
            target: 'file',
            filePath,
            maxBytes: 120,
        })

        logger.info('第一条'.repeat(20))
        logger.info('第二条'.repeat(20))

        assert.equal(existsSync(filePath), true)
        assert.equal(existsSync(`${filePath}.1`), true)
        assert.match(readFileSync(`${filePath}.1`, 'utf8'), /第一条/)
        assert.match(readFileSync(filePath, 'utf8'), /第二条/)
    } finally {
        rmSync(dir, {recursive: true, force: true})
    }
})

test('both 目标同时写入控制台与文件', () => {
    const dir = createTempDir()
    const filePath = join(dir, 'node.log')
    try {
        const logger = createLogger('test', 'debug', {
            target: 'both',
            filePath,
        })

        logger.info('双目标日志', {nodeId: 'node-1'})

        const content = readFileSync(filePath, 'utf8')
        assert.match(content, /双目标日志/)
        assert.match(content, /node-1/)
    } finally {
        rmSync(dir, {recursive: true, force: true})
    }
})

test('文件不可写时降级为控制台, 不影响调用方', () => {
    const dir = createTempDir()
    const blocker = join(dir, 'blocker')
    writeFileSync(blocker, 'occupied')
    try {
        const logger = createLogger('test', 'debug', {
            target: 'file',
            filePath: join(blocker, 'node.log'),
        })

        assert.doesNotThrow(() => logger.info('目录被文件占用'))
        assert.equal(logger.errorCount, 0)
    } finally {
        rmSync(dir, {recursive: true, force: true})
    }
})
