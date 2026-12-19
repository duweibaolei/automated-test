/**
 * 测试管理域类型，字段来源：03_test_management.sql + 用例管理原型
 *
 * @Author ByDWL
 */
import type {EnableStatus, Id, ScopeType} from '@/types/common'

// 自动化状态
export type AutomationStatus = 'automated' | 'partial' | 'manual' | 'unknown'

// 来源
export type CaseSource = 'auto' | 'manual' | 'hybrid' | 'imported'

// 用例状态
export type CaseStatus = 'active' | 'unstable' | 'disabled' | 'draft'

// 优先级
export type CasePriority = 'P0' | 'P1' | 'P2'

// 动作类型
export type ActionType = 'click' | 'fill' | 'select' | 'waitFor' | 'hover' | 'scroll' | 'navigate' | 'assert'

// 断言类型
export type AssertType = 'url_contains' | 'visible' | 'text_match' | 'value_contains' | 'attribute'

// 定位类型
export type LocatorType = 'css' | 'xpath' | 'id' | 'data-testid' | 'name'

// 节点类型（与影响范围类型同源）
export type LinkNodeType = ScopeType

// 用例已绑定标签（用例详情与列表）
export interface CaseTagBrief {
    id: Id
    tagName: string
    tagColor: string
}

// 用例已绑定链路（用例详情与列表）
export interface CaseLinkBrief {
    id: Id
    linkNo: string
    linkName: string
}

// 用例已绑定测试数据集（用例详情与列表）
export interface CaseDataSetBrief {
    id: Id
    setName: string
}

// 测试用例，对应 test_case 表
export interface TestCase {
    id: Id
    caseNo: string
    caseName: string
    moduleName: string
    source: CaseSource
    // 自动化状态，由来源派生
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

// 用例覆盖范围，对应 case_scope_relation 表
export interface CaseScopeRelation {
    id: Id
    caseId?: Id
    scopeType: ScopeType
    scopePathPattern: string
    createdAt?: string
    updatedAt?: string
}

// 用例详情，含覆盖范围清单
export interface TestCaseDetail extends TestCase {
    scopeRelations: CaseScopeRelation[]
}

// 覆盖范围入参
export interface CaseScopePayload {
    scopeType: ScopeType
    scopePathPattern: string
}

// AI 生成用例步骤
export interface GeneratedCaseStep {
    action: string
    target?: string
    value?: string
}

// AI 生成草稿的冲突类型
export type CaseConflictType = 'NONE' | 'DUPLICATE_AUTO' | 'SUGGEST_UPDATE'

// AI 生成用例草稿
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

// AI 用例生成入参
export interface GenerateTestCasesPayload {
    pageUrl: string
    pageDescription: string
    requirement?: string
    moduleName: string
    scopes?: CaseScopePayload[]
    maxCases?: number
    preview?: boolean
    // 确认落库时回传预览结果中的 AI 来源
    generationSource?: string
    testCases?: GeneratedCaseDraft[]
}

// AI 用例生成结果
export interface TestCaseGenerationResult {
    preview: boolean
    source?: string
    llmStatus?: string
    testCases: GeneratedCaseDraft[]
    skipped: string[]
    suggestions?: string[]
}

// 外部用例导入支持的文件格式
export type CaseImportFormat = 'csv' | 'json'

// 外部用例导入行状态
export type CaseImportRowStatus = 'VALID' | 'SUGGEST_UPDATE' | 'DUPLICATE_AUTO' | 'INVALID'

// 外部用例导入行结果
export interface TestCaseImportRow {
    rowNo: number
    caseName?: string
    moduleName?: string
    status: CaseImportRowStatus
    conflictType?: CaseConflictType
    existingCaseId?: Id
    errors: string[]
}

// 外部用例导入结果（预览与落库共用）
export interface TestCaseImportResult {
    format: CaseImportFormat
    totalCount: number
    validCount: number
    duplicateCount: number
    invalidCount: number
    rows: TestCaseImportRow[]
    createdIds: Id[]
}

// 合并后的用例步骤入参，顺序由数组顺序决定
export interface MergeCaseStepPayload {
    elementId?: Id
    actionType: string
    actionValue?: string
    assertType?: string
    assertValue?: string
    waitTimeout?: number
}

// 合并 AI 建议入参
export interface MergeGeneratedCasePayload {
    expectedVersion?: number
    caseName?: string
    description?: string
    preCondition?: string
    priority?: CasePriority
    steps?: MergeCaseStepPayload[]
}

// 创建用例入参，用例编号由后端生成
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

// 更新用例入参；scopes 为空表示不改动覆盖范围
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

// 用例步骤，对应 case_step 表
export interface CaseStep {
    id: Id
    caseId?: Id
    stepOrder: number
    elementId?: Id
    elementName?: string
    actionType: ActionType
    actionValue?: string
    assertType?: AssertType
    assertValue?: string
    waitTimeout?: number
    description?: string
}

// 用例步骤增改入参，顺序由 steps 接口或排序接口决定
export interface CaseStepPayload {
    elementId?: Id
    actionType: string
    actionValue?: string
    assertType?: string
    assertValue?: string
    waitTimeout?: number
    description?: string
}

// 页面元素，对应 page_element 表
export interface PageElement {
    id: Id
    elementCode: string
    elementName: string
    pageName: string
    locatorType: LocatorType
    locatorValue: string
    backupLocatorType?: LocatorType
    backupLocatorValue?: string
    description?: string
    source: CaseSource
    status: EnableStatus
    createdAt?: string
    updatedAt?: string
}

// 页面元素新增入参
export interface CreatePageElementPayload {
    elementCode: string
    elementName: string
    pageName: string
    locatorType: LocatorType
    locatorValue: string
    backupLocatorType?: LocatorType
    backupLocatorValue?: string
    description?: string
    source?: CaseSource
}

// 页面元素更新入参（不允许修改元素编码）
export interface UpdatePageElementPayload {
    elementName: string
    pageName: string
    locatorType: LocatorType
    locatorValue: string
    backupLocatorType?: LocatorType
    backupLocatorValue?: string
    description?: string
    status?: EnableStatus
}

// 业务链路节点，对应 link_node 表
export interface LinkNode {
    id: Id
    linkId?: Id
    nodeOrder: number
    nodeType: LinkNodeType
    nodeName: string
    nodeIdentifier: string
    assertRule?: string
}

// 业务链路，对应 business_link 表
export interface BusinessLink {
    id: Id
    linkNo: string
    linkName: string
    description?: string
    source: CaseSource
    status: EnableStatus
    version: number
    createdBy?: string
    updatedBy?: string
    updatedAt?: string
    caseCount?: number
    nodes?: LinkNode[]
}

// 业务链路新增入参
export interface CreateBusinessLinkPayload {
    linkName: string
    description?: string
    source?: CaseSource
}

// 业务链路更新入参（不含节点）
export interface UpdateBusinessLinkPayload {
    linkName: string
    description?: string
    source?: CaseSource
    status?: EnableStatus
}

// 用例标签，对应 case_tag 表
export interface CaseTag {
    id: Id
    tagName: string
    tagColor: string
    boundCaseCount?: number
    createdAt?: string
    updatedAt?: string
}

// 用例标签新增入参
export interface CreateCaseTagPayload {
    tagName: string
    tagColor: string
}

// 用例标签更新入参
export interface UpdateCaseTagPayload {
    tagName: string
    tagColor: string
}

// 测试数据集，对应 test_data_set 表
export interface TestDataSet {
    id: Id
    setName: string
    description?: string
    dataJson: string
    content: Record<string, unknown>
    source: 'auto' | 'manual'
    createdBy: string
    createdAt?: string
    updatedAt: string
}

// 测试数据集新增入参
export interface CreateTestDataSetPayload {
    setName: string
    description?: string
    dataJson: string
    source?: 'auto' | 'manual'
}

// 测试数据集更新入参
export interface UpdateTestDataSetPayload {
    setName: string
    description?: string
    dataJson: string
    source?: 'auto' | 'manual'
}

// 用例版本，对应 case_version 表
export interface CaseVersion {
    id: Id
    caseId: Id
    version: number
    changeSummary: string
    modifiedBy?: Id
    createdAt: string
    isCurrent: boolean
}

// 用例列表统计
export interface TestCaseStats {
    total: number
    autoCount: number
    manualCount: number
    hybridCount: number
    affectedCount: number
}
