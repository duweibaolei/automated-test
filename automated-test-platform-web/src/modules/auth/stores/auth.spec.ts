/**
 * 登录态权限加载测试
 *
 * @Author ByDWL
 */
import {beforeEach, describe, expect, it, vi} from 'vitest'
import {createPinia, setActivePinia} from 'pinia'
import {useAuthStore} from './auth'

const {getMyPermissionsMock} = vi.hoisted(() => ({
    getMyPermissionsMock: vi.fn(),
}))

vi.mock('../api', () => ({
    getMyPermissions: getMyPermissionsMock,
    login: vi.fn(),
    logout: vi.fn(),
}))

describe('useAuthStore 权限加载', () => {
    beforeEach(() => {
        setActivePinia(createPinia())
        getMyPermissionsMock.mockReset()
    })

    it('权限加载失败后保持未加载状态并允许下次重试', async () => {
        getMyPermissionsMock.mockRejectedValueOnce(new Error('网络异常'))
        getMyPermissionsMock.mockResolvedValueOnce(['agent:conversation'])
        const store = useAuthStore()

        expect(await store.loadPermissions()).toBe(false)
        expect(store.permissionsLoaded).toBe(false)
        // 未加载时统一放行，最终仍由后端鉴权
        expect(store.hasPermission('agent:memory')).toBe(true)

        expect(await store.loadPermissions()).toBe(true)
        expect(store.permissionsLoaded).toBe(true)
        expect(store.hasPermission('agent:conversation')).toBe(true)
        expect(store.hasPermission('agent:memory')).toBe(false)
        expect(getMyPermissionsMock).toHaveBeenCalledTimes(2)
    })

    it('并发导航共享同一次权限请求', async () => {
        let resolveCodes: (codes: string[]) => void = () => undefined
        getMyPermissionsMock.mockImplementationOnce(
            () =>
                new Promise<string[]>((resolve) => {
                    resolveCodes = resolve
                }),
        )
        const store = useAuthStore()

        const first = store.loadPermissions()
        const second = store.loadPermissions()
        resolveCodes(['agent:conversation'])

        expect(await first).toBe(true)
        expect(await second).toBe(true)
        expect(getMyPermissionsMock).toHaveBeenCalledTimes(1)
    })

    it('登录态切换后旧代际的权限响应被丢弃', async () => {
        let resolveOld: (codes: string[]) => void = () => undefined
        getMyPermissionsMock.mockImplementationOnce(
            () =>
                new Promise<string[]>((resolve) => {
                    resolveOld = resolve
                }),
        )
        getMyPermissionsMock.mockResolvedValueOnce(['agent:memory'])
        const store = useAuthStore()

        const pending = store.loadPermissions()
        store.reset()
        resolveOld(['agent:conversation'])

        expect(await pending).toBe(false)
        expect(store.permissionsLoaded).toBe(false)
        expect(store.permissions).toEqual([])

        // 新代际请求正常写入，且不被旧请求的 finally 清掉共享请求
        expect(await store.loadPermissions()).toBe(true)
        expect(store.permissions).toEqual(['agent:memory'])
        expect(getMyPermissionsMock).toHaveBeenCalledTimes(2)
    })
})
