/**
 * 环境变量类型，与后端 EnvVariableVO / Command 对齐
 *
 * @Author ByDWL
 */
import type {Id, PageQuery} from '@/types/common'

// 环境变量视图对象，对应 EnvVariableVO（敏感变量的值固定为 ******）
export interface EnvironmentVariableItem {
    id: Id
    envId: Id | null
    varKey: string
    varValue: string
    hasValue: boolean
    description?: string
    isSecret: boolean
    createdAt?: string
    updatedAt?: string
}

// 环境变量分页查询参数
export interface EnvVariableQuery extends PageQuery {
    envId?: Id
    globalOnly?: boolean
    varKey?: string
}

// 创建环境变量，对应 EnvVariableCreateCommand
export interface EnvVariableCreatePayload {
    envId?: Id | null
    varKey: string
    varValue: string
    description?: string
    isSecret?: boolean
}

// 更新环境变量，对应 EnvVariableUpdateCommand（变量值为空或掩码表示不修改）
export interface EnvVariableUpdatePayload {
    varValue?: string
    description?: string
    isSecret?: boolean
}
