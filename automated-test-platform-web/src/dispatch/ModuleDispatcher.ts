/**
 * 业务模块调度器
 * 职责：统一注册业务模块清单，校验模块与路由唯一性，并按注册顺序编排路由与菜单
 *
 * @Author ByDWL
 */
import type {RouteRecordRaw} from 'vue-router'
import {MENU_GROUP_DEFINITIONS} from '@/constants/menu'
import type {
    BusinessModuleDefinition,
    MenuGroup,
    ModuleMenuDefinition,
    ModuleRouteDefinition,
    ModuleRouteLayout,
} from '@/types/module'

// 路由归属记录
interface RouteEntry {
    module: BusinessModuleDefinition
    route: ModuleRouteDefinition
}

// 携带菜单配置的路由记录
interface MenuRouteEntry {
    route: ModuleRouteDefinition
    menu: ModuleMenuDefinition
}

export class ModuleDispatcher {
    // 已注册业务模块，保持注册顺序
    private readonly modules = new Map<string, BusinessModuleDefinition>()
    // 路由名称索引
    private readonly routeNameIndex = new Map<string, RouteEntry>()
    // 路由路径索引
    private readonly routePathIndex = new Map<string, RouteEntry>()

    // 注册单个业务模块并校验唯一性
    register(module: BusinessModuleDefinition): this {
        if (this.modules.has(module.key)) {
            throw new Error(`业务模块标识重复：${module.key}`)
        }
        const routeNames = new Set<string>()
        const routePaths = new Set<string>()
        for (const route of module.routes) {
            if (routeNames.has(route.name)) {
                throw new Error(`模块 ${module.key} 内路由名称重复：${route.name}`)
            }
            if (routePaths.has(route.path)) {
                throw new Error(`模块 ${module.key} 内路由路径重复：${route.path}`)
            }
            if (this.routeNameIndex.has(route.name)) {
                throw new Error(`路由名称重复：${route.name}`)
            }
            if (this.routePathIndex.has(route.path)) {
                throw new Error(`路由路径重复：${route.path}`)
            }
            routeNames.add(route.name)
            routePaths.add(route.path)
        }
        this.modules.set(module.key, module)
        for (const route of module.routes) {
            const entry: RouteEntry = {module, route}
            this.routeNameIndex.set(route.name, entry)
            this.routePathIndex.set(route.path, entry)
        }
        return this
    }

    // 按给定顺序批量注册业务模块
    registerAll(modules: readonly BusinessModuleDefinition[]): this {
        modules.forEach((module) => this.register(module))
        return this
    }

    // 按注册顺序返回全部业务模块
    listModules(): readonly BusinessModuleDefinition[] {
        return Array.from(this.modules.values())
    }

    // 按模块标识查询业务模块
    getModule(key: string): BusinessModuleDefinition | undefined {
        return this.modules.get(key)
    }

    // 按布局归属生成路由记录，menu 标记由菜单配置推导
    getRoutes(layout: ModuleRouteLayout): RouteRecordRaw[] {
        const records: RouteRecordRaw[] = []
        for (const module of this.modules.values()) {
            for (const route of module.routes) {
                if ((route.layout ?? 'workspace') !== layout) {
                    continue
                }
                records.push({
                    path: route.path,
                    name: route.name,
                    component: route.component,
                    meta: {...route.meta, menu: Boolean(route.menu)},
                })
            }
        }
        return records
    }

    // 按分组定义顺序编排侧边菜单，菜单权限取自对应路由 meta
    getMenuGroups(): MenuGroup[] {
        return MENU_GROUP_DEFINITIONS.map((group) => ({
            key: group.key,
            label: group.label,
            items: this.listRoutesWithMenu()
                .filter(({menu}) => menu.group === group.key)
                .map(({route, menu}) => ({
                    key: route.path,
                    label: menu.label,
                    icon: menu.icon,
                    permission: route.meta.permission,
                })),
        }))
    }

    // 按路由名称查找所属业务模块
    resolveModuleByRouteName(name: string): BusinessModuleDefinition | undefined {
        return this.routeNameIndex.get(name)?.module
    }

    // 按路由路径查找所属业务模块
    resolveModuleByPath(path: string): BusinessModuleDefinition | undefined {
        return this.routePathIndex.get(path)?.module
    }

    // 收集声明了菜单配置的路由
    private listRoutesWithMenu(): MenuRouteEntry[] {
        const entries: MenuRouteEntry[] = []
        for (const module of this.modules.values()) {
            for (const route of module.routes) {
                if (route.menu) {
                    entries.push({route, menu: route.menu})
                }
            }
        }
        return entries
    }
}
