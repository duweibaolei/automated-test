/**
 * 认证业务模块清单
 *
 * @Author ByDWL
 */
import {ROUTE_NAMES, ROUTE_PATHS} from '@/constants/route'
import type {BusinessModuleDefinition} from '@/types/module'

// 认证模块：登录页独立于基础布局
export const authModule: BusinessModuleDefinition = {
    key: 'auth',
    title: '认证',
    routes: [
        {
            path: ROUTE_PATHS.LOGIN,
            name: ROUTE_NAMES.LOGIN,
            component: () => import('./LoginView.vue'),
            meta: {title: '登录', requiresAuth: false},
            layout: 'blank',
        },
    ],
}
