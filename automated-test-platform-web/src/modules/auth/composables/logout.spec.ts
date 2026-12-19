/**
 * 退出登录流程测试
 *
 * @Author ByDWL
 */
import {describe, expect, it, vi} from 'vitest'
import {message} from 'ant-design-vue'
import type {Router} from 'vue-router'
import type {useAuthStore} from '../stores/auth'
import {logoutAndRedirect} from './logout'

// 判断对象是否具备退出登录所需的最小形态
function isAuthStoreLike(value: unknown): value is ReturnType<typeof useAuthStore> {
    if (typeof value !== 'object' || value === null) {
        return false
    }
    return typeof (value as { logout?: unknown }).logout === 'function'
}

// 判断对象是否具备路由跳转所需的最小形态
function isRouterLike(value: unknown): value is Router {
    if (typeof value !== 'object' || value === null) {
        return false
    }
    return typeof (value as { replace?: unknown }).replace === 'function'
}

// 构造只记录跳转的路由替身
function buildRouter(): Router {
    const router = {replace: vi.fn().mockResolvedValue(undefined)}
    if (!isRouterLike(router)) {
        throw new Error('路由替身不符合 Router 约定')
    }
    return router
}

describe('logoutAndRedirect', () => {
    it('退出接口失败时仍清理本地登录态并回到登录页', async () => {
        const successSpy = vi
            .spyOn(message, 'success')
            .mockImplementation(() => ({}) as ReturnType<typeof message.success>)
        const router = buildRouter()
        const authStore = {logout: vi.fn().mockRejectedValue(new Error('退出接口失败'))}
        if (!isAuthStoreLike(authStore)) {
            throw new Error('登录态替身不符合 useAuthStore 约定')
        }

        await logoutAndRedirect(authStore, router)

        expect(authStore.logout).toHaveBeenCalledTimes(1)
        expect(successSpy).not.toHaveBeenCalled()
        expect(router.replace).toHaveBeenCalledWith(ROUTE_PATHS.LOGIN)
        successSpy.mockRestore()
    })

    it('退出接口成功时提示并回到登录页', async () => {
        const successSpy = vi
            .spyOn(message, 'success')
            .mockImplementation(() => ({}) as ReturnType<typeof message.success>)
        const router = buildRouter()
        const authStore = {logout: vi.fn().mockResolvedValue(undefined)}
        if (!isAuthStoreLike(authStore)) {
            throw new Error('登录态替身不符合 useAuthStore 约定')
        }

        await logoutAndRedirect(authStore, router)

        expect(successSpy).toHaveBeenCalledWith('已退出登录')
        expect(router.replace).toHaveBeenCalledWith(ROUTE_PATHS.LOGIN)
        successSpy.mockRestore()
    })
})
