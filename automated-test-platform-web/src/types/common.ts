/**
 * 通用类型定义
 *
 * @Author ByDWL
 */

// 主键类型，后端主键为雪花 ID（19 位），超出 JavaScript 安全整数范围，统一按字符串处理，禁止转换为 number。
export type Id = string

// 启用状态：1-启用、0-禁用
export type EnableStatus = 0 | 1

// 统一响应体，与后端 com.dwl.common.result.R 对齐
export interface R<T> {
    code: number
    message: string
    data: T
    timestamp: number
}

// 分页结果，与后端 com.dwl.common.result.PageResult 对齐
export interface PageResult<T> {
    data: T[]
    total: number
    pageNum: number
    pageSize: number
    pages: number
}

// 分页查询参数
export interface PageQuery {
    pageNum: number
    pageSize: number
}

// 分页表格的本地状态
export interface PaginationState {
    current: number
    pageSize: number
    total: number
}

// 通用下拉选项
export interface SelectOption<T extends string | number = string> {
    label: string
    value: T
}

// 影响范围类型（变更分析与业务链路共用）
export type ScopeType = 'frontend_page' | 'frontend_component' | 'backend_api' | 'backend_service' | 'database_table'

// 权限资源类型（角色权限与公共状态映射共用）
export type ResourceType = 'menu' | 'button' | 'api'

// 统计卡视图模型
export interface StatCardItem {
    label: string
    value: string | number
    extra?: string
    accent?: string
}
