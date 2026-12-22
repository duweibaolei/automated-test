/**
 * 路由定义
 * 业务模块路由统一从模块调度入口获取，本文件只维护应用外壳与导航守卫
 *
 * @Author ByDWL
 */
import BasicLayout from '@/layouts/BasicLayout.vue'
import {moduleDispatcher} from '@/dispatch'
import {ROUTE_NAMES, ROUTE_PATHS, ROUTE_QUERY_KEYS} from '@/constants/route'

const routes: RouteRecordRaw[] = [
    ...moduleDispatcher.getRoutes('blank'),
    {
        path: ROUTE_PATHS.ROOT,
        component: BasicLayout,
        redirect: ROUTE_PATHS.DASHBOARD,
        children: moduleDispatcher.getRoutes('workspace'),
    },
    {
        path: '/:pathMatch(.*)*',
        name: ROUTE_NAMES.NOT_FOUND,
        component: () => import('@/views/error/NotFoundView.vue'),
        meta: {title: '页面不存在', requiresAuth: false},
    },
]

const router = createRouter({
    history: createWebHistory(),
    routes,
    scrollBehavior: () => ({top: 0}),
})

router.beforeEach(async (to) => {
    const token = getAccessToken()
    if (to.meta.requiresAuth && !token) {
        return {
            name: ROUTE_NAMES.LOGIN,
            query: {[ROUTE_QUERY_KEYS.REDIRECT]: to.fullPath},
        }
    }
    if (to.name === ROUTE_NAMES.LOGIN && token) {
        return {name: ROUTE_NAMES.DASHBOARD}
    }
    if (token) {
        const authStore = useAuthStore()
        // 权限加载失败时保持未加载状态并放行，由后端鉴权兜底；下次导航会重新加载，避免页面被永久重定向
        const permissionsReady = await authStore.loadPermissions()
        if (permissionsReady && to.meta.permission && !authStore.hasPermission(to.meta.permission)) {
            return {name: ROUTE_NAMES.DASHBOARD}
        }
    }
    document.title = to.meta.title
        ? `${to.meta.title} · ${import.meta.env.VITE_APP_TITLE}`
        : import.meta.env.VITE_APP_TITLE
    return true
})

export default router
