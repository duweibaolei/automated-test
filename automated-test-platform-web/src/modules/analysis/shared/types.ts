/**
 * 代码变更分析域类型，字段与后端 VO / Command 对齐
 *
 * 来源：ChangeAnalysisVO、ChangeAnalysisDetailVO、AffectedScopeVO、GitCommitVO、
 *
 * @Author ByDWL
 */
import type {Id, ScopeType} from '@/types/common'
import type {AutomationStatus, CasePriority, CaseStatus} from '@/modules/testcase/shared/types'

// 触发来源
export type AnalysisTriggerSource = 'auto' | 'manual'

// 风险等级
export type RiskLevel = 'high' | 'medium' | 'low'

// 分析状态
export type AnalysisStatus = 'pending' | 'running' | 'completed' | 'failed'

// 变更分析，对应后端 ChangeAnalysisVO
export interface ChangeAnalysis {
    id: Id
    analysisNo: string
    repoId: Id
    // 仓库名称，由后端按页批量补齐
    repoName?: string
    branch: string
    // 关联提交数量
    commitCount?: number
    // 影响范围数量，不含符号级条目
    affectedScopeCount?: number
    startCommitHash?: string
    endCommitHash?: string
    triggerSource: AnalysisTriggerSource
    triggerUserId?: Id
    // AI 风险等级
    riskLevel?: RiskLevel
    // 手动调整后的风险等级
    riskLevelManual?: RiskLevel
    riskAdjustReason?: string
    aiSummary?: string
    aiTestSuggestion?: string
    // AI 摘要状态：pending-待生成、generating-生成中、generated-已生成、unavailable-不可用
    aiSummaryStatus?: 'pending' | 'generating' | 'generated' | 'unavailable'
    // AI 摘要不可用原因
    aiSummaryError?: string
    // AI 摘要来源：llm 真实模型、heuristic 服务内启发式
    aiSummarySource?: string
    manualDescription?: string
    status: AnalysisStatus
    createdAt: string
    updatedAt?: string
}

// 影响类型
export type ImpactKind =
    | 'changed_file'
    | 'direct_dependent'
    | 'transitive_dependent'
    | 'symbol'
    | 'changed_symbol'
    | 'manual_added'
    | 'unknown'

// 影响范围，对应后端 AffectedScopeVO
export interface AffectedScope {
    id: Id
    analysisId: Id
    scopeType: ScopeType
    scopeName: string
    scopePath: string
    // 影响类型
    impactKind?: ImpactKind | null
    // 影响依据
    evidence?: string | null
    // 是否纳入回归范围：1-是、0-否
    selectedForRegression?: number
    // 回归入选原因，由后端按影响类型推导
    selectionReason?: string | null
    // 条目来源：auto 自动分析、manual 人工新增或覆盖
    selectionSource?: 'auto' | 'manual'
    // 自动基线快照，人工新增条目为空
    autoSelectedForRegression?: number | null
    // 人工调整/新增原因
    manualReason?: string | null
    // 最后人工操作人
    manualUserId?: Id | null
    // 最后人工操作时间
    manualAdjustedAt?: string | null
    createdAt?: string
    updatedAt?: string
}

// Git 提交记录，对应后端 GitCommitVO
export interface GitCommit {
    id: Id
    repoId: Id
    commitHash: string
    branch: string
    authorName: string
    authorEmail?: string
    commitMessage: string
    commitTime?: string
    additions?: number
    deletions?: number
    changedFiles?: number
    triggerSource?: AnalysisTriggerSource
    createdAt?: string
}

// 变更分析详情，对应后端 ChangeAnalysisDetailVO
export interface ChangeAnalysisDetail {
    analysis: ChangeAnalysis
    scopes: AffectedScope[]
    commits: GitCommit[]
    // 变更文件路径列表，由后端解析持久化 JSON 得到
    changedFilePaths?: string[]
    // 变更文件数
    changedFiles?: number | null
    // 新增行数
    additions?: number | null
    // 删除行数
    deletions?: number | null
    // 差异补丁是否因超出上限被截断
    diffTruncated?: boolean | null
    // 风险分数，老数据可能为空
    riskScore?: number | null
    // 风险评分依据，按因素列出贡献分
    riskFactors?: RiskFactor[] | null
}

// 影响关系图节点类型：file 或 CodeAnalysisScopeType 枚举编码
export type ImpactGraphNodeType = 'file' | ScopeType

// 影响关系图节点，对应后端 ImpactGraphNodeVO
export interface ImpactGraphNode {
    id: string
    type: ImpactGraphNodeType
    name: string
    path: string
    // 是否变更产生方
    changed: boolean
}

// 影响关系图边，对应后端 ImpactGraphEdgeVO
export interface ImpactGraphEdge {
    from: string
    to: string
    // 边类型复用影响类型 impact_kind
    kind: ImpactKind
    evidence?: string | null
}

// 影响关系图元信息，对应后端 ImpactGraphMetaVO
export interface ImpactGraphMeta {
    analysisId: Id
    analysisNo: string
    nodeCount: number
    edgeCount: number
    changedFileCount: number
    scopeCount: number
    // 是否退化为变更文件到范围的星形图
    starFallback: boolean
}

// 影响关系图，对应后端 ImpactGraphVO
export interface ImpactGraph {
    nodes: ImpactGraphNode[]
    edges: ImpactGraphEdge[]
    meta: ImpactGraphMeta
}

// 手动发起分析入参，对应后端 CreateChangeAnalysisCommand
export interface CreateChangeAnalysisPayload {
    repoId: Id
    branch: string
    startCommitHash?: string
    endCommitHash?: string
    triggerSource: 'manual'
    triggerUserId?: Id
    commitId?: Id
    commitMessage?: string
    changedFiles?: number
    additions?: number
    deletions?: number
    // 手动补充变更说明，创建时写入
    manualDescription?: string
}

// 变更分析统计概览，对应后端 ChangeAnalysisStatisticsVO
export interface ChangeAnalysisStatistics {
    total: number
    completed: number
    running: number
    failed: number
    highRisk: number
    mediumRisk: number
    lowRisk: number
    autoTriggered: number
    manualTriggered: number
}

// 变更分析统计概览查询参数
export interface ChangeAnalysisStatisticsQuery {
    repoId?: Id
    branch?: string
    triggerSource?: AnalysisTriggerSource
}

// 变更列表筛选
export type AnalysisFilter = 'all' | 'auto' | 'manual'

// 影响类型
export type AffectedType = 'added' | 'modified' | 'deleted' | 'risk_affected'

// 处理状态
export type HandlingStatus = 'pending' | 'tested' | 'bypassed'

// 推荐动作
export type RecommendedAction = 'none' | 'create_case' | 'update_case' | 'archive_case' | 'review_and_test'

// 风险因素，对应后端 RiskFactorVO
export interface RiskFactor {
    code?: string | null
    name?: string | null
    // 贡献分，老数据可能为空
    score?: number | null
    description?: string | null
}

// 风险评估，对应后端 RiskAssessmentVO
export interface RiskAssessment {
    analysisId: Id
    analysisNo: string
    repoId: Id
    branch: string
    triggerSource?: AnalysisTriggerSource | null
    status?: AnalysisStatus | null
    // AI 风险等级
    riskLevel?: RiskLevel | null
    // 手动调整后的风险等级
    riskLevelManual?: RiskLevel | null
    // 生效风险等级
    effectiveRiskLevel?: RiskLevel | null
    riskAdjustReason?: string | null
    // 风险分数，老数据可能为空
    riskScore?: number | null
    // 风险因素，老数据可能为空
    riskFactors?: RiskFactor[] | null
    commitCount?: number | null
    latestCommitHash?: string | null
    latestCommitMessage?: string | null
    latestCommitAuthor?: string | null
    latestCommitTime?: string | null
    changedFiles?: number | null
    additions?: number | null
    deletions?: number | null
    affectedScopeCount?: number | null
    affectedCaseCount?: number | null
    pendingCaseCount?: number | null
    needUpdateCount?: number | null
    needNewCount?: number | null
    createdAt?: string | null
}

// 受影响用例，对应后端 AffectedCaseVO
export interface AffectedCase {
    relationId: Id
    analysisId: Id
    caseId: Id
    caseNo?: string | null
    caseName?: string | null
    moduleName?: string | null
    priority?: CasePriority | null
    caseStatus?: CaseStatus | null
    affectedType?: AffectedType | null
    handlingStatus?: HandlingStatus | null
    automationStatus?: AutomationStatus | null
    recommendedAction?: RecommendedAction | null
    createdAt?: string | null
    updatedAt?: string | null
}
