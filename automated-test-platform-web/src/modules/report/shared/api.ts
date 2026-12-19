/**
 * 质量报告接口
 *
 * @Author ByDWL
 */
import {actionDownload, actionRequest} from '@/api/request'
import {createCrudApi} from '@/api/crud'
import {DEFECT_STATUS, REPORT_STATUS, TRIGGER_SOURCE} from '@/constants/status'
import type {ReportExportFormat} from '@/constants/report'

// 报告查询参数
export interface ReportQuery extends PageQuery {
    taskId?: Id
    keyword?: string
    reportType?: string
    status?: string
}

// 分页查询测试报告
export async function pageReports(query: ReportQuery): Promise<PageResult<TestReport>> {
    const result = await actionRequest<PageResult<BackendTestReport>>('testReport.pageReports', query)
    return {
        ...result,
        data: result.data.map(toTestReport),
    }
}

// 查询报告详情
export async function getReport(id: Id): Promise<TestReport> {
    const report = await actionRequest<BackendTestReport>('testReport.reportDetail', {id})
    return toTestReport(report)
}

// 报告人工结论与备注载荷
export interface ReportConclusionPayload {
    conclusion: string
    remark: string
}

// 更新报告人工结论与备注
export async function updateReportConclusion(id: Id, payload: ReportConclusionPayload): Promise<void> {
    await actionRequest<void>('testReport.updateConclusion', {...payload, id})
}

// 发布报告
export async function publishReport(id: Id): Promise<void> {
    await actionRequest<void>('testReport.publish', {id})
}

// 导出文件响应
export interface ExportFile {
    blob: Blob
    fileName?: string
}

// 下载报告导出文件
export async function downloadReportExport(id: Id, format: ReportExportFormat): Promise<ExportFile> {
    return downloadAction('testReport.export', {target: 'report', id, format})
}

// 下载质量趋势导出文件
export async function downloadTrendExport(days: number, format: ReportExportFormat): Promise<ExportFile> {
    return downloadAction('testReport.export', {target: 'trend', days, format})
}

// 下载动作文件并解析文件名
async function downloadAction(action: string, payload: Record<string, string | number>): Promise<ExportFile> {
    const response = await actionDownload(action, payload)
    const disposition = String(response.headers['content-disposition'] ?? '')
    const encoded = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
    const plain = /filename="?([^";]+)"?/i.exec(disposition)
    const fileName = encoded ? decodeURIComponent(encoded[1]) : plain ? plain[1] : undefined
    return {blob: response.data, fileName}
}

// 查询报告失败用例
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

// 手动标记失败原因载荷
export interface ManualFailurePayload {
    failureReason: FailureReason
    description: string
}

// AI 根因分析结果
export interface RootCauseDetail {
    executionId: Id
    reportId?: Id
    possibleCause: string
    confidence: number
    fixSuggestion?: string
    modelVersion?: string
    analyzedAt?: string
}

// 触发 AI 根因分析
export async function analyzeFailedCaseRootCause(reportId: Id, executionId: Id): Promise<RootCauseDetail> {
    const row = await actionRequest<BackendRootCause>('testReport.analyzeRootCause', {id: reportId, executionId})
    return toRootCauseDetail(row)
}

// 后端根因 → 页面根因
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

// 手动标记失败原因
export async function markFailedCase(reportId: Id, executionId: Id, payload: ManualFailurePayload): Promise<void> {
    await actionRequest<void>('testReport.markFailure', {...payload, id: reportId, executionId})
}

// 缺陷查询参数
export interface DefectQuery extends PageQuery {
    reportId?: Id
    status?: DefectStatus
    severity?: DefectSeverity
}

// 缺陷录入 / 编辑载荷
export interface DefectPayload {
    defectTitle: string
    severity: DefectSeverity
    description?: string
    executionId?: Id
    caseId?: Id
    reportId?: Id
}

// 缺陷通用资源客户端
const defectCrudApi = createCrudApi<PageResult<BackendDefect>, DefectPayload, DefectPayload, DefectQuery>('defect')

// 分页查询缺陷
export async function pageDefects(query: DefectQuery): Promise<PageResult<DefectRecord>> {
    const result = await defectCrudApi.list(query)
    return {
        ...result,
        data: result.data.map(toDefectRecord),
    }
}

// 录入缺陷
export async function createDefect(payload: DefectPayload): Promise<Id> {
    return defectCrudApi.create(payload)
}

// 编辑缺陷
export async function updateDefect(id: Id, payload: DefectPayload): Promise<void> {
    await defectCrudApi.update(id, payload)
}

// 缺陷状态流转：resolve、close、reopen
function transitionDefect(id: Id, operation: 'resolve' | 'close' | 'reopen'): Promise<void> {
    return actionRequest<void>('defect.transition', {id, operation})
}

// 解决缺陷
export async function resolveDefect(id: Id): Promise<void> {
    await transitionDefect(id, 'resolve')
}

// 关闭缺陷
export async function closeDefect(id: Id): Promise<void> {
    await transitionDefect(id, 'close')
}

// 重新打开缺陷
export async function reopenDefect(id: Id): Promise<void> {
    await transitionDefect(id, 'reopen')
}

// 删除缺陷
export async function deleteDefect(id: Id): Promise<void> {
    await defectCrudApi.delete(id)
}

// 后端缺陷 → 页面缺陷
function toDefectRecord(defect: BackendDefect): DefectRecord {
    return {
        id: defect.id,
        defectNo: defect.defectNo,
        defectTitle: defect.defectTitle,
        severity: (defect.severity ?? 'major') as DefectSeverity,
        description: defect.description ?? undefined,
        executionId: defect.executionId ?? undefined,
        caseId: defect.caseId ?? undefined,
        caseNo: defect.caseNo ?? undefined,
        commitId: defect.commitId ?? undefined,
        reportId: defect.reportId ?? undefined,
        status: (defect.status ?? DEFECT_STATUS.OPEN) as DefectStatus,
        createdBy: defect.createdBy == null ? undefined : String(defect.createdBy),
        resolvedBy: defect.resolvedBy == null ? undefined : String(defect.resolvedBy),
        resolvedAt: defect.resolvedAt ?? undefined,
        createdAt: defect.createdAt ?? '',
    }
}

// 链路分析结果
export interface LinkAnalysisResult {
    items: LinkAnalysisItem[]
    overview: LinkOverview
}

// 查询报告的链路分析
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

// 变更质量结果
export interface ChangeQualityResult {
    items: ChangeQualityItem[]
    overview: ChangeQualityOverview
}

// 查询报告的变更质量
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

// 查询质量趋势（原始日统计，按日期汇总多维度行）
export async function listQualityTrend(days: number = DEFAULT_TREND_DAYS): Promise<QualityDailyStats[]> {
    const rows = await actionRequest<BackendQualityTrend[]>('testReport.qualityTrend', {days})
    const byDate = new Map<string, QualityDailyStats>()
    for (const row of rows) {
        const passed = row.totalPassed ?? 0
        const failed = row.totalFailed ?? 0
        const existing = byDate.get(row.statDate)
        if (!existing) {
            byDate.set(row.statDate, {
                id: row.statDate,
                statDate: row.statDate,
                totalCases: row.totalCases ?? 0,
                executedCases: row.totalExecuted ?? 0,
                passedCount: passed,
                failedCount: failed,
                passRate: passRateOf(passed, failed),
                newDefects: row.newDefects ?? 0,
                resolvedDefects: row.resolvedDefects ?? 0,
                autoCases: row.autoCases ?? 0,
                manualCases: row.manualCases ?? 0,
                hybridCases: row.hybridCases ?? 0,
            })
            continue
        }
        existing.totalCases += row.totalCases ?? 0
        existing.executedCases += row.totalExecuted ?? 0
        existing.passedCount += passed
        existing.failedCount += failed
        existing.passRate = passRateOf(existing.passedCount, existing.failedCount)
        existing.newDefects += row.newDefects ?? 0
        existing.resolvedDefects += row.resolvedDefects ?? 0
        existing.autoCases += row.autoCases ?? 0
        existing.manualCases += row.manualCases ?? 0
        existing.hybridCases += row.hybridCases ?? 0
    }
    return Array.from(byDate.values()).sort((left, right) => left.statDate.localeCompare(right.statDate))
}

// 通过率口径：pass/(pass+fail)，跳过不计入分母
function passRateOf(passed: number, failed: number): number {
    return percentOf(passed, passed + failed, 2)
}

// 查询质量趋势（页面趋势点）
export async function listQualityTrendPoints(days: number = DEFAULT_TREND_DAYS): Promise<QualityTrendPoint[]> {
    const stats = await listQualityTrend(days)
    return stats.map((item) => ({
        statDate: item.statDate,
        executedCases: item.executedCases,
        passRate: item.passRate,
        newDefects: item.newDefects,
        autoCases: item.autoCases,
        manualCases: item.manualCases,
        hybridCases: item.hybridCases,
    }))
}

// 后端报告 → 页面报告
function toTestReport(report: BackendTestReport): TestReport {
    return {
        id: report.id,
        reportNo: report.reportNo,
        taskId: report.taskId ?? undefined,
        taskName: report.taskName ?? undefined,
        reportType: (report.reportType ?? 'task') as TestReport['reportType'],
        triggerSource: (report.triggerSource ?? TRIGGER_SOURCE.MANUAL) as TestReport['triggerSource'],
        totalCount: report.totalCount ?? 0,
        passedCount: report.passedCount ?? 0,
        failedCount: report.failedCount ?? 0,
        skippedCount: report.skippedCount ?? 0,
        passRate: report.passRate ?? 0,
        durationMs: report.durationMs ?? 0,
        aiSummary: report.aiSummary ?? undefined,
        aiFixSuggestion: report.aiSuggestion ?? undefined,
        aiAnalyzed: report.aiAnalyzed === NUMERIC_FLAG_TRUE,
        manualConclusion: report.manualConclusion ?? undefined,
        manualNote: report.manualRemark ?? undefined,
        status: (report.status ?? REPORT_STATUS.DRAFT) as TestReport['status'],
        createdAt: report.createdAt ?? '',
    }
}
