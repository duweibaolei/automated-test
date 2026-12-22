/**
 * 失败用例、根因、链路分析与变更质量接口。
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'
import type {Id} from '@/types/common'
import type {
    BackendChangeQualityResult,
    BackendFailedCase,
    BackendLinkAnalysisResult,
    BackendRootCause,
} from '../backend-types'
import type {
    ChangeQualityItem,
    ChangeQualityOverview,
    FailedCaseDetail,
    FailureReason,
    LinkAnalysisItem,
    LinkOverview,
} from '../report-types'

/** 手动标记失败原因载荷 */
export interface ManualFailurePayload {
    failureReason: FailureReason
    description: string
}

/** AI 根因分析结果 */
export interface RootCauseDetail {
    executionId: Id
    reportId?: Id
    possibleCause: string
    confidence: number
    fixSuggestion?: string
    modelVersion?: string
    analyzedAt?: string
}

/** 链路分析结果 */
export interface LinkAnalysisResult {
    items: LinkAnalysisItem[]
    overview: LinkOverview
}

/** 变更质量结果 */
export interface ChangeQualityResult {
    items: ChangeQualityItem[]
    overview: ChangeQualityOverview
}

/** 查询报告失败用例 */
export async function listFailedCases(reportId: Id): Promise<FailedCaseDetail[]> {
    const rows = await actionRequest<BackendFailedCase[]>('testReport.failedCases', {id: reportId})
    return rows.map((row) => ({
        executionId: row.executionId,
        caseId: row.caseId,
        caseNo: row.caseNo ?? '',
        caseName: row.caseName ?? '',
        failedStep: row.failedStep == null ? '-' : String(row.failedStep),
        errorMessage: row.errorMessage ?? undefined,
        screenshotUrl: row.screenshotUrl ?? undefined,
        manualReason: (row.manualReason ?? undefined) as FailureReason | undefined,
        manualRemark: row.manualRemark ?? undefined,
        aiRootCause: row.aiRootCause ?? undefined,
        aiConfidence: row.aiConfidence ?? undefined,
    }))
}

/** 触发 AI 根因分析 */
export async function analyzeFailedCaseRootCause(reportId: Id, executionId: Id): Promise<RootCauseDetail> {
    const row = await actionRequest<BackendRootCause>('testReport.analyzeRootCause', {id: reportId, executionId})
    return toRootCauseDetail(row)
}

/** 手动标记失败原因 */
export async function markFailedCase(reportId: Id, executionId: Id, payload: ManualFailurePayload): Promise<void> {
    await actionRequest<void>('testReport.markFailure', {...payload, id: reportId, executionId})
}

/** 查询报告的链路分析 */
export async function getLinkAnalysis(reportId: Id): Promise<LinkAnalysisResult> {
    const result = await actionRequest<BackendLinkAnalysisResult>('testReport.linkAnalysis', {id: reportId})
    return {
        items: result.items.map((item) => ({
            id: item.id,
            linkNo: item.linkNo,
            linkName: item.linkName,
            passRate: item.passRate ?? 0,
            executedCases: item.executedCases ?? 0,
            failedCases: item.failedCases ?? 0,
            avgDurationMs: item.avgDurationMs ?? 0,
            nodes: (item.nodes ?? []).map((node) => ({
                name: node.name,
                type: node.type,
                passRate: node.passRate ?? 0,
                status: node.status,
                caseCount: node.caseCount ?? 0,
            })),
        })),
        overview: {
            total: result.overview?.total ?? 0,
            healthy: result.overview?.healthy ?? 0,
            risk: result.overview?.risk ?? 0,
            abnormal: result.overview?.abnormal ?? 0,
        },
    }
}

/** 查询报告的变更质量 */
export async function getChangeQuality(reportId: Id): Promise<ChangeQualityResult> {
    const result = await actionRequest<BackendChangeQualityResult>('testReport.changeQuality', {id: reportId})
    return {
        items: result.items.map((item) => ({
            id: item.id,
            analysisNo: item.analysisNo,
            analysisName: item.analysisName,
            branchName: item.branchName ?? '',
            version: item.version ?? '',
            addedLines: item.addedLines ?? 0,
            deletedLines: item.deletedLines ?? 0,
            codeVolumePercent: item.codeVolumePercent ?? 0,
            newDefects: item.newDefects ?? 0,
            defectSummary: item.defectSummary ?? '',
            passRate: item.passRate ?? 0,
            cases: (item.cases ?? []).map((detail) => ({
                caseId: detail.caseId,
                caseNo: detail.caseNo ?? '',
                caseName: detail.caseName ?? '',
                executionCount: detail.executionCount ?? 0,
                passedCount: detail.passedCount ?? 0,
                failedCount: detail.failedCount ?? 0,
                passRate: detail.passRate ?? 0,
                defectCount: detail.defectCount ?? 0,
            })),
        })),
        overview: {
            analysisTotal: result.overview?.analysisTotal ?? 0,
            changedLines: result.overview?.changedLines ?? 0,
            avgPassRate: result.overview?.avgPassRate ?? 0,
            newDefects: result.overview?.newDefects ?? 0,
        },
    }
}

/** 后端根因 → 页面根因 */
function toRootCauseDetail(row: BackendRootCause): RootCauseDetail {
    return {
        executionId: row.executionId,
        reportId: row.reportId ?? undefined,
        possibleCause: row.possibleCause,
        confidence: row.confidence ?? 0,
        fixSuggestion: row.fixSuggestion ?? undefined,
        modelVersion: row.modelVersion ?? undefined,
        analyzedAt: row.analyzedAt ?? undefined,
    }
}
