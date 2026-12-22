/**
 * 测试用例、AI 生成、导入合并与版本统计类型。
 *
 * @Author ByDWL
 */
import type {Id, ScopeType} from '@/types/common'
import type {CaseDataSetBrief, CaseLinkBrief, CaseTagBrief} from './binding-types'
import type {AutomationStatus, CasePriority, CaseSource, CaseStatus} from './common-types'
import type {CaseStep, MergeCaseStepPayload} from './step-types'

/** 测试用例，对应 test_case 表 */
export interface TestCase {
    id: Id
    caseNo: string
    caseName: string
    moduleName: string
    source: CaseSource
    /** 自动化状态，由来源派生 */
    automationStatus?: AutomationStatus
    status: CaseStatus
    healthScore: number
    priority: CasePriority
    version: number
    description?: string
    preCondition?: string
    envId?: Id
    createdBy?: Id
    lastModifiedBy?: Id
    createdAt?: string
    updatedAt?: string
    affected?: boolean
    tags?: CaseTagBrief[]
    links?: CaseLinkBrief[]
    dataSets?: CaseDataSetBrief[]
    steps?: CaseStep[]
}

/** 用例覆盖范围，对应 case_scope_relation 表 */
export interface CaseScopeRelation {
    id: Id
    caseId?: Id
    scopeType: ScopeType
    scopePathPattern: string
    createdAt?: string
    updatedAt?: string
}

/** 用例详情，含覆盖范围清单 */
export interface TestCaseDetail extends TestCase {
    scopeRelations: CaseScopeRelation[]
}

/** 覆盖范围入参 */
export interface CaseScopePayload {
    scopeType: ScopeType
    scopePathPattern: string
}

/** AI 生成用例步骤 */
export interface GeneratedCaseStep {
    action: string
    target?: string
    value?: string
}

/** AI 生成草稿的冲突类型 */
export type CaseConflictType = 'NONE' | 'DUPLICATE_AUTO' | 'SUGGEST_UPDATE'

/** AI 生成用例草稿 */
export interface GeneratedCaseDraft {
    id?: Id
    caseNo?: string
    name: string
    duplicate?: boolean
    conflictType?: CaseConflictType
    existingCaseId?: Id
    existingSource?: CaseSource
    existingVersion?: number
    steps: GeneratedCaseStep[]
    assertions: string[]
}

/** AI 用例生成入参 */
export interface GenerateTestCasesPayload {
    pageUrl: string
    pageDescription: string
    requirement?: string
    moduleName: string
    scopes?: CaseScopePayload[]
    maxCases?: number
    preview?: boolean
    /** 确认落库时回传预览结果中的 AI 来源 */
    generationSource?: string
    testCases?: GeneratedCaseDraft[]
}

/** AI 用例生成结果 */
export interface TestCaseGenerationResult {
    preview: boolean
    source?: string
    llmStatus?: string
    testCases: GeneratedCaseDraft[]
    skipped: string[]
    suggestions?: string[]
}

/** 外部用例导入支持的文件格式 */
export type CaseImportFormat = 'csv' | 'json'

/** 外部用例导入行状态 */
export type CaseImportRowStatus = 'VALID' | 'SUGGEST_UPDATE' | 'DUPLICATE_AUTO' | 'INVALID'

/** 外部用例导入行结果 */
export interface TestCaseImportRow {
    rowNo: number
    caseName?: string
    moduleName?: string
    status: CaseImportRowStatus
    conflictType?: CaseConflictType
    existingCaseId?: Id
    errors: string[]
}

/** 外部用例导入结果（预览与落库共用） */
export interface TestCaseImportResult {
    format: CaseImportFormat
    totalCount: number
    validCount: number
    duplicateCount: number
    invalidCount: number
    rows: TestCaseImportRow[]
    createdIds: Id[]
}

/** 合并 AI 建议入参 */
export interface MergeGeneratedCasePayload {
    expectedVersion?: number
    caseName?: string
    description?: string
    preCondition?: string
    priority?: CasePriority
    steps?: MergeCaseStepPayload[]
}

/** 创建用例入参，用例编号由后端生成 */
export interface CreateTestCasePayload {
    caseName: string
    moduleName?: string
    source?: CaseSource
    priority?: CasePriority
    description?: string
    preCondition?: string
    envId?: Id
    scopes?: CaseScopePayload[]
}

/** 更新用例入参；scopes 为空表示不改动覆盖范围 */
export interface UpdateTestCasePayload {
    caseName?: string
    moduleName?: string
    source?: CaseSource
    priority?: CasePriority
    status?: CaseStatus
    description?: string
    preCondition?: string
    envId?: Id
    scopes?: CaseScopePayload[]
}

/** 用例版本，对应 case_version 表 */
export interface CaseVersion {
    id: Id
    caseId: Id
    version: number
    changeSummary: string
    modifiedBy?: Id
    createdAt: string
    isCurrent: boolean
}

/** 用例列表统计 */
export interface TestCaseStats {
    total: number
    autoCount: number
    manualCount: number
    hybridCount: number
    affectedCount: number
}
