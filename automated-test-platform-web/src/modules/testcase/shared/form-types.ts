/**
 * 测试管理域共享表单状态类型
 * 职责：统一维护业务链路、页面元素、标签与数据集新建/编辑表单契约
 *
 * @Author ByDWL
 */
import type {EnableStatus} from '@/types/common'
import type {LocatorType} from './types'

// 业务链路表单（新建/编辑共用）
export interface LinkFormState {
    linkName: string
    description: string
    source: 'manual' | 'auto'
    status: EnableStatus
}

// 页面元素表单（新建/编辑共用）
export interface ElementFormState {
    elementCode: string
    elementName: string
    pageName: string
    locatorType: LocatorType
    locatorValue: string
    backupLocatorType?: LocatorType
    backupLocatorValue: string
    description: string
    status: EnableStatus
}

// 标签表单（新建/编辑共用）
export interface TagFormState {
    tagName: string
    tagColor: string
}

// 数据集表单（新建/编辑共用）
export interface DataSetFormState {
    setName: string
    description: string
    dataJson: string
    source: 'auto' | 'manual'
}
