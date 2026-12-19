/**
 * 测试用例页面局部类型：展示模型、表单与页签标识
 *
 * @Author ByDWL
 */
import type {CasePriority, CaseScopePayload, CaseSource, CaseStatus} from '../shared/types'

// 已绑定标签、链路和数据集的统一展示结构，不改变后端实体类型
export interface CaseBindingItem {
    id: Id
    label: string
    color?: string
}

// 页内页签标识
export type TestCaseTabKey = 'cases' | 'links' | 'elements' | 'tags' | 'datasets'

// AI 用例生成的页面信息与可选覆盖范围
export interface AiCaseGenerateFormState {
    pageUrl: string
    pageDescription: string
    requirement: string
    moduleName: string
    maxCases: number
    scopeType: ScopeType | ''
    scopePath: string
}

// AI 合并前允许调整的基础用例信息
export interface AiCaseMergeFormState {
    caseName: string
    priority: CasePriority
    description: string
    preCondition: string
}

// 用例表单（新建/编辑共用）
export interface CaseFormState {
    caseName: string
    moduleName?: string
    source: CaseSource
    priority: CasePriority
    status: CaseStatus
    preCondition: string
    description: string
    scopes: CaseScopePayload[]
}
