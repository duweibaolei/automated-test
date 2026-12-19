/**
 * 路由定义
 *
 * @Author ByDWL
 */
import BasicLayout from '@/layouts/BasicLayout.vue'
import {ROUTE_NAMES, ROUTE_PATHS, ROUTE_QUERY_KEYS} from '@/constants/route'
import {PERM_AUDIT_LOG} from '@/constants/permission'

const routes: RouteRecordRaw[] = [
    {
        path: ROUTE_PATHS.LOGIN,
        name: ROUTE_NAMES.LOGIN,
        component: () => import('@/modules/auth/LoginView.vue'),
        meta: {title: '登录', requiresAuth: false},
    },
    {
        path: ROUTE_PATHS.ROOT,
        component: BasicLayout,
        redirect: ROUTE_PATHS.DASHBOARD,
        children: [
            {
                path: ROUTE_PATHS.DASHBOARD,
                name: ROUTE_NAMES.DASHBOARD,
                component: () => import('@/modules/dashboard/DashboardView.vue'),
                meta: {title: '工作台', requiresAuth: true, menu: true},
            },
            {
                path: ROUTE_PATHS.ANALYSIS,
                name: ROUTE_NAMES.ANALYSIS,
                component: () => import('@/modules/analysis/change/ChangeAnalysisView.vue'),
                meta: {title: '代码变更分析', requiresAuth: true, menu: true},
            },
            {
                path: ROUTE_PATHS.TESTCASES,
                name: ROUTE_NAMES.TESTCASES,
                component: () => import('@/modules/testcase/case/TestCaseView.vue'),
                meta: {title: '测试用例与业务链路管理', requiresAuth: true, menu: true},
            },
            {
                path: ROUTE_PATHS.TASKS,
                name: ROUTE_NAMES.TASKS,
                component: () => import('@/modules/task/execution/TaskCenterView.vue'),
                meta: {title: '测试任务中心', requiresAuth: true, menu: true},
            },
            {
                path: ROUTE_PATHS.REPORTS,
                name: ROUTE_NAMES.REPORTS,
                component: () => import('@/modules/report/ReportCenterView.vue'),
                meta: {title: '质量报告中心', requiresAuth: true, menu: true},
            },
            {
                path: ROUTE_PATHS.AGENT_CONVERSATIONS,
                name: ROUTE_NAMES.AGENT_CONVERSATIONS,
                component: () => import('@/modules/agent/conversation/ConversationHistoryView.vue'),
                meta: {
                    title: 'Agent 会话历史',
                    requiresAuth: true,
                    menu: true,
                    permission: PERM_CONVERSATION,
                },
            },
            {
                path: ROUTE_PATHS.AGENT_MEMORIES,
                name: ROUTE_NAMES.AGENT_MEMORIES,
                component: () => import('@/modules/agent/memory/MemoryListView.vue'),
                meta: {
                    title: 'Agent 记忆',
                    requiresAuth: true,
                    menu: true,
                    permission: PERM_MEMORY,
                },
            },
            {
                path: ROUTE_PATHS.SYSTEM,
                name: ROUTE_NAMES.SYSTEM,
                component: () => import('@/modules/system/SystemSettingsView.vue'),
                meta: {title: '系统设置', requiresAuth: true, menu: true},
            },
            {
                path: ROUTE_PATHS.AUDIT_LOGS,
                name: ROUTE_NAMES.AUDIT_LOGS,
                component: () => import('@/modules/system/audit/AuditLogView.vue'),
                meta: {
                    title: '审计日志',
                    requiresAuth: true,
                    menu: true,
                    permission: PERM_AUDIT_LOG,
                },
            },
        ],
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
