/**
 * 组装器测试
 * 验证依赖装配完成后调度入口已登记全部业务模块，且组件注入关系可正常构造
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createNodeComponents} from '../../src/app/assembler.js'
import {loadConfig} from '../../src/config/index.js'

/**
 * 构建静默日志器
 *
 * @returns {object} 日志器
 */
function silentLogger() {
    return {
        debug() {
        },
        info() {
        },
        warn() {
        },
        error() {
        },
        errorCount: 0,
    }
}

test('组装器创建全部组件并登记统一调度模块', () => {
    const config = loadConfig({EXEC_NODE_TOKEN: 'test-node-token'})
    const components = createNodeComponents({
        config,
        log: silentLogger(),
        browserManager: {
            startIdleReclaim() {
            },
            closeAll: async () => {
            },
            snapshot: () => ({browsers: []}),
        },
    })

    assert.equal(typeof components.consumer.handle, 'function')
    assert.equal(typeof components.resultPublisher.publish, 'function')
    assert.equal(typeof components.logPublisher.publish, 'function')
    assert.deepEqual(
        components.scheduler.modules().map((item) => item.name),
        [
            'browser-idle-reclaim',
            'messaging-broker',
            'task-execution-consumer',
            'debug-execution-consumer',
            'debug-control-consumer',
            'cancel-consumer',
            'heartbeat',
            'browser-manager',
        ],
    )
})
