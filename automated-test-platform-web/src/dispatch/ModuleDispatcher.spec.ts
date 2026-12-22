/**
 * 业务模块调度器测试
 * 覆盖模块注册校验、路由聚合与菜单编排
 *
 * @Author ByDWL
 */
import {MENU_GROUP_DEFINITIONS, MENU_GROUP_KEYS} from '@/constants/menu'
import {PERM_AUDIT_LOG, PERM_CONVERSATION, PERM_MEMORY} from '@/constants/permission'
import {ROUTE_PATHS} from '@/constants/route'
import {moduleDispatcher, ModuleDispatcher} from './index'
import type {BusinessModuleDefinition} from '@/types/module'

describe('ModuleDispatcher', () => {
    it('按顺序注册全部业务模块', () => {
        expect(moduleDispatcher.listModules().map((module) => module.key)).toEqual([
            'auth',
            'dashboard',
            'analysis',
            'testcase',
            'task',
            'report',
            'agent',
            'system',
        ])
    })

    it('按布局聚合路由并保留菜单标记', () => {
        const blankRoutes = moduleDispatcher.getRoutes('blank')
        expect(blankRoutes).toHaveLength(1)
        expect(blankRoutes[0].path).toBe(ROUTE_PATHS.LOGIN)
        expect(blankRoutes[0].meta?.menu).toBe(false)

        const workspaceRoutes = moduleDispatcher.getRoutes('workspace')
        expect(workspaceRoutes.map((route) => route.path)).toEqual([
            ROUTE_PATHS.DASHBOARD,
            ROUTE_PATHS.ANALYSIS,
            ROUTE_PATHS.TESTCASES,
            ROUTE_PATHS.TASKS,
            ROUTE_PATHS.REPORTS,
            ROUTE_PATHS.AGENT_CONVERSATIONS,
            ROUTE_PATHS.AGENT_MEMORIES,
            ROUTE_PATHS.SYSTEM,
            ROUTE_PATHS.AUDIT_LOGS,
        ])
        expect(workspaceRoutes.every((route) => route.meta?.menu === true)).toBe(true)
    })

    it('按分组定义顺序编排菜单，权限取自路由元信息', () => {
        const groups = moduleDispatcher.getMenuGroups()
        expect(groups.map((group) => group.key)).toEqual(MENU_GROUP_DEFINITIONS.map((group) => group.key))
        expect(groups.map((group) => group.label)).toEqual(['概览', '业务模块', 'Agent', '系统'])

        const business = groups.find((group) => group.key === MENU_GROUP_KEYS.BUSINESS)
        expect(business?.items.map((item) => item.key)).toEqual([
            ROUTE_PATHS.ANALYSIS,
            ROUTE_PATHS.TESTCASES,
            ROUTE_PATHS.TASKS,
            ROUTE_PATHS.REPORTS,
        ])
        expect(business?.items.map((item) => item.label)).toEqual(['变更分析', '用例管理', '任务中心', '质量报告'])

        const agent = groups.find((group) => group.key === MENU_GROUP_KEYS.AGENT)
        expect(agent?.items.map((item) => item.permission)).toEqual([PERM_CONVERSATION, PERM_MEMORY])

        const system = groups.find((group) => group.key === MENU_GROUP_KEYS.SYSTEM)
        expect(system?.items.map((item) => item.key)).toEqual([ROUTE_PATHS.SYSTEM, ROUTE_PATHS.AUDIT_LOGS])
        expect(system?.items[1].permission).toBe(PERM_AUDIT_LOG)
    })

    it('按路由名称与路径反查所属业务模块', () => {
        expect(moduleDispatcher.resolveModuleByRouteName('audit-logs')?.key).toBe('system')
        expect(moduleDispatcher.resolveModuleByPath(ROUTE_PATHS.TASKS)?.key).toBe('task')
        expect(moduleDispatcher.resolveModuleByPath('/not-exist')).toBeUndefined()
    })

    it('拒绝重复的模块标识、路由名称与路由路径', () => {
        const createModule = (key: string, path: string, name: string): BusinessModuleDefinition => ({
            key,
            title: key,
            routes: [
                {
                    path,
                    name,
                    component: async () => ({default: {render: () => null}}),
                    meta: {title: key},
                },
            ],
        })

        const dispatcher = new ModuleDispatcher()
        dispatcher.register(createModule('alpha', '/alpha', 'alpha'))
        expect(() => dispatcher.register(createModule('alpha', '/beta', 'beta'))).toThrow('业务模块标识重复')
        expect(() => dispatcher.register(createModule('beta', '/beta', 'alpha'))).toThrow('路由名称重复')
        expect(() => dispatcher.register(createModule('beta', '/alpha', 'beta'))).toThrow('路由路径重复')
    })
})
