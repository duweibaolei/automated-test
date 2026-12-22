/**
 * 环境配置类型，与后端 EnvironmentVO / Command 对齐
 *
 * @Author ByDWL
 */
import type {EnableStatus, PageQuery} from '@/types/common'
import type {EnvironmentOption} from '../shared/types'

// 环境编码
export type EnvCode = 'dev' | 'sit' | 'uat' | 'prod' | 'custom'

// 环境视图对象，对应 EnvironmentVO
export interface EnvironmentItem extends EnvironmentOption {
    baseUrl: string
    description?: string
    createdAt?: string
    updatedAt?: string
}

// 环境分页查询参数
export interface EnvironmentQuery extends PageQuery {
    envCode?: string
    envName?: string
    status?: EnableStatus
}

// 创建环境，对应 CreateEnvironmentCommand
export interface EnvironmentCreatePayload {
    envCode: string
    envName: string
    baseUrl: string
    description?: string
}

// 更新环境，对应 UpdateEnvironmentCommand
export interface EnvironmentUpdatePayload extends EnvironmentCreatePayload {
    status: EnableStatus
}
