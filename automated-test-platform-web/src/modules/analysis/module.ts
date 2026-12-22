/**
 * 变更分析业务模块清单
 *
 * @Author ByDWL
 */
import {FileSearchOutlined} from '@ant-design/icons-vue'
import {MENU_GROUP_KEYS} from '@/constants/menu'
import {ROUTE_NAMES, ROUTE_PATHS} from '@/constants/route'
import type {BusinessModuleDefinition} from '@/types/module'

// 变更分析模块
export const analysisModule: BusinessModuleDefinition = {
    key: 'analysis',
    title: '变更分析',
    routes: [
        {
            path: ROUTE_PATHS.ANALYSIS,
            name: ROUTE_NAMES.ANALYSIS,
            component: () => import('./change/ChangeAnalysisView.vue'),
            meta: {title: '代码变更分析', requiresAuth: true},
            menu: {group: MENU_GROUP_KEYS.BUSINESS, label: '变更分析', icon: FileSearchOutlined},
        },
    ],
}
