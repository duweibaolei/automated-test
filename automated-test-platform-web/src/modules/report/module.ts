/**
 * 质量报告业务模块清单
 *
 * @Author ByDWL
 */
import {FileTextOutlined} from '@ant-design/icons-vue'
import {MENU_GROUP_KEYS} from '@/constants/menu'
import {ROUTE_NAMES, ROUTE_PATHS} from '@/constants/route'
import type {BusinessModuleDefinition} from '@/types/module'

// 质量报告模块
export const reportModule: BusinessModuleDefinition = {
    key: 'report',
    title: '质量报告',
    routes: [
        {
            path: ROUTE_PATHS.REPORTS,
            name: ROUTE_NAMES.REPORTS,
            component: () => import('./ReportCenterView.vue'),
            meta: {title: '质量报告中心', requiresAuth: true},
            menu: {group: MENU_GROUP_KEYS.BUSINESS, label: '质量报告', icon: FileTextOutlined},
        },
    ],
}
