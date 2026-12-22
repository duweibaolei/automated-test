/**
 * 退出登录流程
 * 职责：无论退出接口成败都清理本地登录态并回到登录页，避免停留在半登录态
 *
 * @Author ByDWL
 */
import type {Router} from 'vue-router'

// 退出登录所需的最小登录态契约
interface LogoutAuthStore {
    logout: () => Promise<void>
}

// 退出登录并跳转登录页；接口失败不阻断登录态清理与跳转，失败提示由请求层统一弹出
export async function logoutAndRedirect(authStore: LogoutAuthStore, router: Router): Promise<void> {
    try {
        await authStore.logout()
        message.success('已退出登录')
    } catch {
        // 失败提示由请求层统一弹出，避免重复弹两次
    } finally {
        await router.replace(ROUTE_PATHS.LOGIN)
    }
}
