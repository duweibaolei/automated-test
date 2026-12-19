/**
 * 质量报告域类型，字段来源：05_quality_report.sql + 质量报告原型
 *
 * @Author ByDWL
 */
import type {Id} from '@/types/common'

// 报告类型
export type ReportType = 'task' | 'link' | 'change'

// 报告状态
export type ReportStatus = 'draft' | 'published'

// 失败原因
export type FailureReason = 'bug' | 'flaky' | 'env'

// 缺陷严重程度
export type DefectSeverity = 'critical' | 'major' | 'minor' | 'trivial'

// 缺陷状态
export type DefectStatus = 'open' | 'resolved' | 'closed' | 'reopened' | 'deferred' | 'wont_fix'

// 测试报告，对应 test_report 表
export interface TestReport {
    id: Id
    reportNo: string
    taskId?: Id
    // 任务执行次数，同一任务重跑时递增
    attemptNo?: number
    taskName?: string
    reportType: ReportType
    triggerSource: 'auto' | 'manual'
    totalCount: number
    passedCount: number
    failedCount: number
    skippedCount: number
    passRate: number
    durationMs: number
    aiSummary?: string
    aiFixSuggestion?: string
    aiAnalyzed: boolean
    manualConclusion?: string
    manualNote?: string
    status: ReportStatus
    createdAt: string
}

// 手动失败标记，对应 manual_failure_mark 表
export interface ManualFailureMark {
    id: Id
    executionId: Id
    failureReason: FailureReason
    remark?: string
    markedBy: string
    markedAt: string
}

// 失败用例明细（报告页聚合展示）
export interface FailedCaseDetail {
    executionId: Id
    caseId: Id
    caseNo: string
    caseName: string
    failedStep: string
    errorMessage?: string
    aiRootCause?: string
    aiConfidence?: number
    manualReason?: FailureReason
    manualRemark?: string
}

// 缺陷记录，对应 defect_record 表
export interface DefectRecord {
    id: Id
    defectNo: string
    defectTitle: string
    severity: DefectSeverity
    description?: string
    executionId?: Id
    caseId?: Id
    caseNo?: string
    commitId?: Id
    reportId?: Id
    status: DefectStatus
    createdBy?: string
    resolvedBy?: string
    resolvedAt?: string
    createdAt: string
}

// 质量日统计，对应 quality_daily_stats 表
export interface QualityDailyStats {
    id: Id
    statDate: string
    totalCases: number
    executedCases: number
    passedCount: number
    failedCount: number
    passRate: number
    newDefects: number
    resolvedDefects: number
    autoCases: number
    manualCases: number
    hybridCases: number
}

// 链路分析节点（报告页展示）
export interface LinkAnalysisNode {
    name: string
    type: string
    passRate: number
    status: 'passed' | 'failed' | 'warning'
    caseCount?: number
}

// 链路分析卡片
export interface LinkAnalysisItem {
    id: Id
    linkNo: string
    linkName: string
    passRate: number
    executedCases: number
    failedCases: number
    avgDurationMs: number
    nodes: LinkAnalysisNode[]
}

// 链路分析统计
export interface LinkOverview {
    total: number
    healthy: number
    risk: number
    abnormal: number
}

// 报告中心统计
export interface ReportOverview {
    todayReports: number
    passRate: number
    openDefects: number
    publishedReports: number
}

// 变更用例质量明细（用例粒度）
export interface ChangeCaseQualityItem {
    caseId: Id
    caseNo: string
    caseName: string
    executionCount: number
    passedCount: number
    failedCount: number
    passRate: number
    defectCount: number
}

// 变更质量明细（报告页聚合展示）
export interface ChangeQualityItem {
    id: Id
    analysisNo: string
    analysisName: string
    branchName: string
    version: string
    addedLines: number
    deletedLines: number
    codeVolumePercent: number
    newDefects: number
    defectSummary: string
    passRate: number
    fixRate?: number
    fixSummary?: string
    cases?: ChangeCaseQualityItem[]
}

// 变更质量统计
export interface ChangeQualityOverview {
    analysisTotal: number
    changedLines: number
    avgPassRate: number
    newDefects: number
}

// 趋势统计概览
export interface TrendOverview {
    executedCases: number
    executedDelta: string
    avgPassRate: number
    passRateDelta: string
    newDefects: number
    defectDensity: string
    automationRate: number
    automationDelta: string
    avgDuration: string
    durationDelta: string
}

// 用例来源分布
export interface CaseSourceDistribution {
    name: string
    value: number
}

// 质量日趋势点
export interface QualityTrendPoint {
    statDate: string
    executedCases: number
    passRate: number
    newDefects: number
    autoCases: number
    manualCases: number
    hybridCases: number
    note?: string
}
