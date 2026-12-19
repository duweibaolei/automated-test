/**
 * 浏览器管理器测试
 * 覆盖初始化失败清理与会话引用释放
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createBrowserManager} from '../../src/modules/browser/browser-manager.js'

const noopLog = {
    info() {
    },
    warn() {
    },
}

function createBrowserHarness({newContext, newPage} = {}) {
    let contextCloseCount = 0
    const context = {
        close: async () => {
            contextCloseCount += 1
        },
        newPage: newPage || (async () => ({video: null})),
    }
    const browser = {
        isConnected: () => true,
        newContext: newContext || (async () => context),
        close: async () => {
        },
    }
    const manager = createBrowserManager({
        log: noopLog,
        engineProvider: () => ({
            launch: async () => browser,
        }),
    })
    return {
        manager,
        context,
        getContextCloseCount: () => contextCloseCount,
    }
}

test('页面创建失败时关闭上下文并释放浏览器会话引用', async () => {
    const harness = createBrowserHarness({
        newPage: async () => {
            throw new Error('页面创建失败')
        },
    })

    await assert.rejects(
        harness.manager.openSession({browserType: 'chromium'}),
        /页面创建失败/,
    )

    assert.equal(harness.getContextCloseCount(), 1)
    assert.equal(harness.manager.snapshot().browsers[0].sessions, 0)
    await harness.manager.closeAll()
})

test('上下文创建失败时仍释放浏览器会话引用', async () => {
    const harness = createBrowserHarness({
        newContext: async () => {
            throw new Error('上下文创建失败')
        },
    })

    await assert.rejects(
        harness.manager.openSession({browserType: 'chromium'}),
        /上下文创建失败/,
    )

    assert.equal(harness.getContextCloseCount(), 0)
    assert.equal(harness.manager.snapshot().browsers[0].sessions, 0)
    await harness.manager.closeAll()
})

test('重复关闭成功会话只释放一次引用', async () => {
    const harness = createBrowserHarness()
    const session = await harness.manager.openSession({
        browserType: 'chromium',
    })

    await session.close()
    await session.close()

    assert.equal(harness.getContextCloseCount(), 1)
    assert.equal(harness.manager.snapshot().browsers[0].sessions, 0)
    await harness.manager.closeAll()
})

test('默认不忽略 HTTPS 证书错误, 配置后按配置生效', async () => {
    let receivedOptions = null
    const newContext = async (options) => {
        receivedOptions = options
        return {
            close: async () => {
            },
            newPage: async () => ({video: null}),
        }
    }
    const defaultHarness = createBrowserHarness({newContext})
    const defaultSession = await defaultHarness.manager.openSession({
        browserType: 'chromium',
    })
    assert.equal(receivedOptions.ignoreHTTPSErrors, false)
    await defaultSession.close()
    await defaultHarness.manager.closeAll()

    const ignoreHarness = createBrowserHarness({newContext})
    const ignoreManager = createBrowserManager({
        log: noopLog,
        ignoreHttpsErrors: true,
        engineProvider: () => ({
            launch: async () => ({
                isConnected: () => true,
                newContext,
                close: async () => {
                },
            }),
        }),
    })
    const session = await ignoreManager.openSession({browserType: 'chromium'})
    assert.equal(receivedOptions.ignoreHTTPSErrors, true)
    await session.close()
    await ignoreManager.closeAll()
})

test('录像路径读取超时后按无录像降级', async () => {
    const page = {
        video: () => ({
            path: () => new Promise(() => {
            }),
        }),
    }
    const manager = createBrowserManager({
        log: noopLog,
        videoPathTimeoutMs: 20,
        engineProvider: () => ({
            launch: async () => ({
                isConnected: () => true,
                newContext: async () => ({
                    close: async () => {
                    },
                    newPage: async () => page,
                }),
                close: async () => {
                },
            }),
        }),
    })

    const session = await manager.openSession({
        browserType: 'chromium',
        recordVideo: true,
        videoDir: null,
    })

    assert.equal(await session.videoPath(), null)
    await session.close()
    await manager.closeAll()
})
