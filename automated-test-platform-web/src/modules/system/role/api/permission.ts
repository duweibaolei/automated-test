/**
 * 权限管理接口
 *
 * @Author ByDWL
 */
import {systemResource} from '../../shared/action'

const permissionResource = systemResource('permission')

// 权限树查询参数
export interface PermissionQuery {
    permissionName?: string
    status?: EnableStatus
}

// 查询权限树
export function getPermissionTree(params?: PermissionQuery): Promise<PermissionNode[]> {
    return permissionResource.query('tree', params)
}

// 查询权限详情
export function getPermission(id: Id): Promise<PermissionNode> {
    return permissionResource.detail(id)
}

// 创建权限
export function createPermission(payload: PermissionPayload): Promise<Id> {
    return permissionResource.create(payload)
}

// 更新权限
export function updatePermission(id: Id, payload: PermissionPayload): Promise<void> {
    return permissionResource.update(id, payload)
}

// 删除权限
export function deletePermission(id: Id): Promise<void> {
    return permissionResource.remove(id)
}
