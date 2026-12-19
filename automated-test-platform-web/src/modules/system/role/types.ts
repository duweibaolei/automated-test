/**
 * 角色与权限类型，与后端 RoleVO / PermissionVO 对齐
 *
 * @Author ByDWL
 */
import type {EnableStatus, Id} from '@/types/common'

// 角色视图对象，对应 RoleVO
export interface RoleItem {
    id: Id
    roleCode: string
    roleName: string
    description: string
    status: EnableStatus
    createdAt?: string
    permissions?: PermissionNode[]
}

// 创建角色，对应 CreateRoleCommand
export interface RoleCreatePayload {
    roleCode: string
    roleName: string
    description?: string
    permissionIds: Id[]
}

// 更新角色，对应 UpdateRoleCommand
export interface RoleUpdatePayload {
    roleName: string
    description?: string
    status: EnableStatus
    permissionIds: Id[]
}

// 资源类型
export type ResourceType = 'menu' | 'button' | 'api'

// 权限树节点，对应 PermissionVO（注意：出参字段名是 permissionType）
export interface PermissionNode {
    id: Id
    parentId?: Id
    permissionName: string
    permissionCode: string
    permissionType: ResourceType
    sortOrder: number
    status: EnableStatus
    children?: PermissionNode[]
}

// 创建/更新权限（入参字段名是 resourceType）
export interface PermissionPayload {
    permissionCode: string
    permissionName: string
    parentId?: Id
    resourceType: ResourceType
    sortOrder?: number
    status?: EnableStatus
}
