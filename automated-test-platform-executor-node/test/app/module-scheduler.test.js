/**
 * 模块生命周期调度器测试
 * 验证启动顺序、逆序停止入口与释放资源、失败回滚和重复登记拦截
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createModuleScheduler} from '../../src/app/module-scheduler.js'

/**
 * 构建测试日志器
 *
 * @param {Array} entries 日志记录
 * @returns {object} 日志器
 */
function buildLog(entries = []) {
    return {
        debug(message, meta) {
            entries.push({level: 'debug', message, meta})
        },
        info(message, meta) {
            entries.push({level: 'info', message, meta})
        },
        warn(message, meta) {
            entries.push({level: 'warn', message, meta})
        },
        error(message, meta) {
            entries.push({level: 'error', message, meta})
        },
    }
}

test('按登记顺序启动，按逆序停止入口与释放资源', async () => {
    const calls = []
    const scheduler = createModuleScheduler({log: buildLog()})
    scheduler
        .register({
            name: 'a',
            start: () => calls.push('start:a'),
            stopIntake: () => calls.push('intake:a'),
            stopFinalize: () => calls.push('final:a'),
        })
        .register({
            name: 'b',
            start: async () => calls.push('start:b'),
            stopFinalize: () => calls.push('final:b'),
        })
        .register({
            name: 'c',
            start: () => calls.push('start:c'),
            stopIntake: () => calls.push('intake:c'),
        })

    await scheduler.startAll()
    await scheduler.stopIntakeAll()
    await scheduler.finalizeAll()

    assert.deepEqual(calls, [
        'start:a',
        'start:b',
        'start:c',
        'intake:c',
        'intake:a',
        'final:b',
        'final:a',
    ])
    assert.deepEqual(
        scheduler.list().map((item) => item.state),
        ['stopped', 'stopped', 'stopped'],
    )
})

test('模块启动失败时回滚已登记模块并抛出原异常', async () => {
    const calls = []
    const logs = []
    const scheduler = createModuleScheduler({log: buildLog(logs)})
    scheduler
        .register({
            name: 'first',
            start: () => calls.push('start:first'),
            stopIntake: () => calls.push('intake:first'),
            stopFinalize: () => calls.push('final:first'),
        })
        .register({
            name: 'broken',
            start: async () => {
                throw new Error('启动失败')
            },
        })

    await assert.rejects(() => scheduler.startAll(), /启动失败/)
    assert.deepEqual(calls, ['start:first', 'intake:first', 'final:first'])
    assert.ok(
        logs.some(
            (entry) =>
                entry.level === 'error' &&
                entry.meta.module === 'broken' &&
                entry.meta.reason.includes('启动失败'),
        ),
    )
})

test('重复登记或缺少名称的模块会被拒绝', () => {
    const scheduler = createModuleScheduler({log: buildLog()})
    scheduler.register({name: 'dup'})

    assert.throws(() => scheduler.register({name: 'dup'}), /重复注册/)
    assert.throws(() => scheduler.register({}), /模块名不能为空/)
})
