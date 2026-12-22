/**
 * 业务模块清单类型定义
 * 路由与菜单由各业务域模块清单声明，统一交给模块调度入口注册与编排
 *
 * @Author ByDWL
 */
import type {Component} from 'vue'
import type {RouteComponent} from 'vue-router'
import type {MenuGroupKey} from '@/constants/menu'

// 业务模块路由挂载布局：blank 顶层独立页面，workspace 基础布局子路由
export type ModuleRouteLayout = 'blank' | 'workspace'

// 页面组件懒加载函数
export type LazyRouteComponent = () => Promise<RouteComponent | { default: RouteComponent }>

// 业务模块路由的菜单展示配置，未配置表示不进入侧边菜单
export interface ModuleMenuDefinition {
    // 所属菜单分组
    group: MenuGroupKey
    // 菜单展示名称
    label: string
    // 菜单图标
    icon: Component
}

// 业务模块路由元信息
export interface ModuleRouteMeta {
    // 页面标题
    title: string
    // 是否需要登录
    requiresAuth?: boolean
    // 访问所需权限码
    permission?: string

    // 其他路由元信息
    [key: string]: unknown
}

// 业务模块路由定义，菜单权限统一取自路由 meta.permission
export interface ModuleRouteDefinition {
    // 路由路径
    path: string
    // 路由名称
    name: string
    // 页面组件懒加载函数
    component: LazyRouteComponent
    // 路由元信息，menu 由菜单配置自动推导
    meta: ModuleRouteMeta
    // 菜单展示配置
    menu?: ModuleMenuDefinition
    // 挂载布局，默认 workspace
    layout?: ModuleRouteLayout
}

// 业务模块清单定义
export interface BusinessModuleDefinition {
    // 模块唯一标识
    key: string
    // 模块名称
    title: string
    // 模块路由清单
    routes: ModuleRouteDefinition[]
}

// 侧边菜单项
export interface MenuItem {
    // 菜单项标识，同时作为跳转路径
    key: string
    // 菜单展示名称
    label: string
    // 菜单图标
    icon: Component
    // 访问该菜单所需的权限码，未配置表示不限制
    permission?: string
}

// 侧边菜单分组
export interface MenuGroup {
    // 分组标识
    key: string
    // 分组名称
    label: string
    // 分组菜单项
    items: MenuItem[]
}
