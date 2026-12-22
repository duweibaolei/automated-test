/**
 * 系统管理域共享类型
 * 存放跨功能复用的只读模型，避免功能之间深层导入私有类型
 *
 * @Author ByDWL
 */
import type {EnableStatus, Id} from '@/types/common'

// 环境只读选项模型（环境变量等功能共享）
export interface EnvironmentOption {
    id: Id
    envCode: string
    envName: string
    status: EnableStatus
}
