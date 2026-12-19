/**
 * 用户管理接口
 *
 * @Author ByDWL
 */
import {systemResource} from '../../shared/action'
import type {ResetPasswordPayload, UserCreatePayload, UserItem, UserQuery, UserUpdatePayload} from '../types'

const userResource = systemResource('user')

// 分页查询用户
export function pageUsers(params: UserQuery): Promise<PageResult<UserItem>> {
    return userResource.page(params)
}

// 查询用户详情
export function getUser(id: Id): Promise<UserItem> {
    return userResource.detail(id)
}

// 创建用户
export function createUser(payload: UserCreatePayload): Promise<Id> {
    return userResource.create(payload)
}

// 更新用户
export function updateUser(id: Id, payload: UserUpdatePayload): Promise<void> {
    return userResource.update(id, payload)
}

// 删除用户
export function deleteUser(id: Id): Promise<void> {
    return userResource.remove(id)
}

// 重置密码
export function resetPassword(id: Id, payload: ResetPasswordPayload): Promise<void> {
    return userResource.command('reset_password', {id, data: payload})
}
