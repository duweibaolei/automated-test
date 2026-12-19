/**
 * 报告域后端视图对象字段镜像（仅接口层使用）
 *
 * @Author ByDWL
 */
import type {Id} from '@/types/common'

// 后端测试报告 VO
export interface BackendTestReport {
    id: Id
    reportNo: string
    taskId?: Id | null
    taskName?: string | null
    reportType?: string
    triggerSource?: string
    totalCount?: number
    passedCount?: number
    failedCount?: number
    skippedCount?: number
    passRate?: number
    durationMs?: number | null
    aiSummary?: string | null
    aiSuggestion?: string | null
    aiAnalyzed?: number
    manualConclusion?: string | null
    manualRemark?: string | null
    status?: string
    createdAt?: string | null
}

// 后端失败用例 VO
export interface BackendFailedCase {
    executionId: Id
    caseId: Id
    caseNo?: string | null
    caseName?: string | null
    status?: string
    failedStep?: number | null
    errorMessage?: string | null
    screenshotUrl?: string | null
    durationMs?: number | null
    startTime?: string | null
    endTime?: string | null
    manualReason?: string | null
    manualRemark?: string | null
    aiRootCause?: string | null
    aiConfidence?: number | null
}

// 后端缺陷记录 VO
export interface BackendDefect {
    id: Id
    defectNo: string
    defectTitle: string
    severity?: string
    description?: string | null
    executionId?: Id | null
    caseId?: Id | null
    caseNo?: string | null
    commitId?: Id | null
    reportId?: Id | null
    status?: string
    createdBy?: Id | null
    resolvedBy?: Id | null
    resolvedAt?: string | null
    createdAt?: string | null
}

// 后端 AI 根因分析 VO
export interface BackendRootCause {
    executionId: Id
    reportId?: Id | null
    possibleCause: string
    confidence?: number | null
    fixSuggestion?: string | null
    modelVersion?: string | null
    analyzedAt?: string | null
}

// 后端链路分析结果
export interface BackendLinkAnalysisResult {
    items: Array<{
        id: Id
        linkNo: string
        linkName: string
        passRate: number
        executedCases: number
        failedCases: number
        avgDurationMs: number
        nodes: Array<{
            name: string
            type: string
            passRate: number
            status: 'passed' | 'warning' | 'failed'
            caseCount: number
        }>
    }>
    overview: {
        total: number
        healthy: number
        risk: number
        abnormal: number
    }
}

// 后端变更用例质量
export interface BackendChangeCaseQuality {
    caseId: Id
    caseNo?: string | null
    caseName?: string | null
    executionCount?: number | null
    passedCount?: number | null
    failedCount?: number | null
    passRate?: number | null
    defectCount?: number | null
}

// 后端变更质量结果
export interface BackendChangeQualityResult {
    items: Array<{
        id: Id
        analysisNo: string
        analysisName: string
        branchName?: string | null
        version?: string | null
        addedLines?: number | null
        deletedLines?: number | null
        codeVolumePercent?: number | null
        newDefects?: number | null
        defectSummary?: string | null
        passRate?: number | null
        cases?: BackendChangeCaseQuality[]
    }>
    overview: {
        analysisTotal: number
        changedLines: number
        avgPassRate: number
        newDefects: number
    }
}

// 后端质量趋势 VO
export interface BackendQualityTrend {
    statDate: string
    envId?: Id | null
    envName?: string | null
    browserType?: string
    totalCases?: number
    totalExecuted?: number
    totalPassed?: number
    totalFailed?: number
    passRate?: number
    newDefects?: number
    resolvedDefects?: number
    autoCases?: number
    manualCases?: number
    hybridCases?: number
}
