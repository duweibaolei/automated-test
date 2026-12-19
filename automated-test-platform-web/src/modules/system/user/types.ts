/**
 * 用户管理类型，与后端 UserVO / Command 对齐
 *
 * @Author ByDWL
 */
import type {EnableStatus, Id, PageQuery} from '@/types/common'

// 用户视图对象，对应 UserVO
export interface UserItem {
    id: Id
    username: string
    realName: string
    email: string
    avatar?: string
    status: EnableStatus
    lastLoginTime?: string
    createdAt?: string
    roleIds: Id[]
    roleNames: string[]
}

// 用户分页查询参数
export interface UserQuery extends PageQuery {
    username?: string
    status?: EnableStatus
}

// 创建用户，对应 CreateUserCommand
export interface UserCreatePayload {
    username: string
    password: string
    realName: string
    email: string
    roleIds: Id[]
}

// 更新用户，对应 UpdateUserCommand
export interface UserUpdatePayload {
    realName: string
    email: string
    avatar?: string
    status: EnableStatus
}

// 重置密码，对应 ResetPasswordCommand
export interface ResetPasswordPayload {
    newPassword: string
}
