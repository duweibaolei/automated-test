/**
 * 测试用例业务模块清单
 *
 * @Author ByDWL
 */
import {ExperimentOutlined} from '@ant-design/icons-vue'
import {MENU_GROUP_KEYS} from '@/constants/menu'
import {ROUTE_NAMES, ROUTE_PATHS} from '@/constants/route'
import type {BusinessModuleDefinition} from '@/types/module'

// 测试用例模块
export const testcaseModule: BusinessModuleDefinition = {
    key: 'testcase',
    title: '测试用例',
    routes: [
        {
            path: ROUTE_PATHS.TESTCASES,
            name: ROUTE_NAMES.TESTCASES,
            component: () => import('./case/TestCaseView.vue'),
            meta: {title: '测试用例与业务链路管理', requiresAuth: true},
            menu: {group: MENU_GROUP_KEYS.BUSINESS, label: '用例管理', icon: ExperimentOutlined},
        },
    ],
}
