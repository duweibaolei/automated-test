/**
 * 工作台业务模块清单
 *
 * @Author ByDWL
 */
import {DashboardOutlined} from '@ant-design/icons-vue'
import {MENU_GROUP_KEYS} from '@/constants/menu'
import {ROUTE_NAMES, ROUTE_PATHS} from '@/constants/route'
import type {BusinessModuleDefinition} from '@/types/module'

// 工作台模块
export const dashboardModule: BusinessModuleDefinition = {
    key: 'dashboard',
    title: '工作台',
    routes: [
        {
            path: ROUTE_PATHS.DASHBOARD,
            name: ROUTE_NAMES.DASHBOARD,
            component: () => import('./DashboardView.vue'),
            meta: {title: '工作台', requiresAuth: true},
            menu: {group: MENU_GROUP_KEYS.OVERVIEW, label: '工作台', icon: DashboardOutlined},
        },
    ],
}
