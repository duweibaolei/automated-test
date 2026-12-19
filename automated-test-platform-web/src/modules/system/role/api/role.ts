/**
 * 角色管理接口
 *
 * @Author ByDWL
 */
import {systemResource} from '../../shared/action'
import type {RoleCreatePayload, RoleItem, RoleUpdatePayload} from '../types'

const roleResource = systemResource('role')

// 查询全部角色
export function listRoles(): Promise<RoleItem[]> {
    return roleResource.query('list')
}

// 查询角色详情（含权限列表）
export function getRole(id: Id): Promise<RoleItem> {
    return roleResource.detail(id)
}

// 创建角色
export function createRole(payload: RoleCreatePayload): Promise<Id> {
    return roleResource.create(payload)
}

// 更新角色
export function updateRole(id: Id, payload: RoleUpdatePayload): Promise<void> {
    return roleResource.update(id, payload)
}

// 删除角色
export function deleteRole(id: Id): Promise<void> {
    return roleResource.remove(id)
}
