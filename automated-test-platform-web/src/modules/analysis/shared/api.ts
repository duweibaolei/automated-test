/**
 * 变更分析接口
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'

// 变更分析分页查询参数
export interface ChangeAnalysisQuery extends PageQuery {
    repoId?: Id
    branch?: string
    riskLevel?: RiskLevel
    status?: AnalysisStatus
    triggerSource?: AnalysisTriggerSource
}

// 分页查询变更分析
export function pageChangeAnalyses(query: ChangeAnalysisQuery): Promise<PageResult<ChangeAnalysis>> {
    return actionRequest<PageResult<ChangeAnalysis>>('changeAnalysis.page', query)
}

// 查询变更分析统计概览
export function getChangeAnalysisStatistics(query: ChangeAnalysisStatisticsQuery): Promise<ChangeAnalysisStatistics> {
    return actionRequest<ChangeAnalysisStatistics>('changeAnalysis.statistics', query)
}

// 查询仓库分支列表
export function listRepositoryBranches(repoId: Id): Promise<string[]> {
    return actionRequest<string[]>('changeAnalysis.listBranches', {repoId})
}

// 查询变更分析详情（含影响范围与关联提交）
export function getChangeAnalysis(id: Id): Promise<ChangeAnalysisDetail> {
    return actionRequest<ChangeAnalysisDetail>('changeAnalysis.getDetail', {id})
}

// 查询影响关系图
export function getImpactGraph(id: Id): Promise<ImpactGraph> {
    return actionRequest<ImpactGraph>('analysis.getImpactGraph', {id})
}

// 手动发起变更分析
export function createChangeAnalysis(payload: CreateChangeAnalysisPayload): Promise<Id> {
    return actionRequest<Id>('changeAnalysis.create', payload)
}

// 风险评估分页查询参数
export interface RiskAssessmentQuery extends PageQuery {
    repoId?: Id
    branch?: string
    riskLevel?: RiskLevel
}

// 受影响用例分页查询参数
export interface AffectedCaseQuery extends PageQuery {
    affectedType?: AffectedType
    handlingStatus?: HandlingStatus
}

// 风险等级调整入参
export interface AdjustRiskLevelPayload {
    riskLevelManual: RiskLevel
    riskAdjustReason?: string
}

// 生成回归任务入参
export interface CreateRegressionTaskPayload {
    taskName?: string
    caseIds?: Id[]
}

// 按变更分析已圈选用例生成待执行回归任务
export function createRegressionTask(id: Id, payload: CreateRegressionTaskPayload = {}): Promise<string> {
    return actionRequest<string>('changeAnalysis.createRegressionTask', {...payload, id})
}

// 分页查询风险评估
export function pageRiskAssessments(query: RiskAssessmentQuery): Promise<PageResult<RiskAssessment>> {
    return actionRequest<PageResult<RiskAssessment>>('changeAnalysis.pageRiskAssessment', query)
}

// 分页查询受影响用例
export function pageAffectedCases(id: Id, query: AffectedCaseQuery): Promise<PageResult<AffectedCase>> {
    return actionRequest<PageResult<AffectedCase>>('changeAnalysis.pageAffectedCases', {...query, id})
}

// 人工调整风险等级
export function adjustRiskLevel(id: Id, payload: AdjustRiskLevelPayload): Promise<void> {
    return actionRequest<void>('changeAnalysis.adjustRiskLevel', {...payload, id})
}

// 单条圈选调整项
export interface ScopeSelectionItemPayload {
    scopeId: Id
    selected: boolean
}

// 批量调整圈选结果入参
export interface UpdateScopeSelectionPayload {
    items: ScopeSelectionItemPayload[]
    reason?: string
}

// 人工新增影响范围入参
export interface AddManualScopePayload {
    scopeType: ScopeType
    scopeName: string
    scopePath: string
    reason?: string
}

// 维护影响范围圈选
function maintainScopeSelection<T>(id: Id, operation: string, payload: object): Promise<T> {
    return actionRequest<T>('changeAnalysis.scopeSelection', {id, operation, ...payload})
}

// 批量人工覆盖圈选结果
export function updateScopeSelection(id: Id, payload: UpdateScopeSelectionPayload): Promise<number> {
    return maintainScopeSelection<number>(id, 'selection_update', payload)
}

// 人工新增影响范围
export function addManualScope(id: Id, payload: AddManualScopePayload): Promise<string> {
    return maintainScopeSelection<string>(id, 'add_manual', payload)
}

// 删除人工新增的影响范围
export function removeManualScope(id: Id, scopeId: Id): Promise<void> {
    return maintainScopeSelection<void>(id, 'remove_manual', {scopeId})
}

// 恢复自动圈选结论
export function resetScopeSelection(id: Id, scopeId: Id): Promise<void> {
    return maintainScopeSelection<void>(id, 'reset_auto', {scopeId})
}
