/**
 * 测试任务业务模块清单
 *
 * @Author ByDWL
 */
import {ThunderboltOutlined} from '@ant-design/icons-vue'
import {MENU_GROUP_KEYS} from '@/constants/menu'
import {ROUTE_NAMES, ROUTE_PATHS} from '@/constants/route'
import type {BusinessModuleDefinition} from '@/types/module'

// 测试任务模块
export const taskModule: BusinessModuleDefinition = {
    key: 'task',
    title: '测试任务',
    routes: [
        {
            path: ROUTE_PATHS.TASKS,
            name: ROUTE_NAMES.TASKS,
            component: () => import('./execution/TaskCenterView.vue'),
            meta: {title: '测试任务中心', requiresAuth: true},
            menu: {group: MENU_GROUP_KEYS.BUSINESS, label: '任务中心', icon: ThunderboltOutlined},
        },
    ],
}
