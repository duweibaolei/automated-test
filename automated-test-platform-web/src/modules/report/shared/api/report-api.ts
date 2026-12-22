/**
 * 质量报告查询、结论、发布与导出接口。
 *
 * @Author ByDWL
 */
import {actionDownload, actionRequest} from '@/api/request'
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'
import {REPORT_STATUS, TRIGGER_SOURCE} from '@/constants/status'
import type {REPORT_EXPORT_FORMAT} from '@/constants/report'
import type {Id, PageQuery, PageResult} from '@/types/common'
import type {BackendTestReport} from '../backend-types'
import type {TestReport} from '../report-types'

/** 报告查询参数 */
export interface ReportQuery extends PageQuery {
    taskId?: Id
    keyword?: string
    reportType?: string
    status?: string
}

/** 报告人工结论与备注载荷 */
export interface ReportConclusionPayload {
    conclusion: string
    remark: string
}

/** 导出文件响应 */
export interface ExportFile {
    blob: Blob
    fileName?: string
}

/** 分页查询测试报告 */
export async function pageReports(query: ReportQuery): Promise<PageResult<TestReport>> {
    const result = await actionRequest<PageResult<BackendTestReport>>('testReport.pageReports', query)
    return {
        ...result,
        data: result.data.map(toTestReport),
    }
}

/** 查询报告详情 */
export async function getReport(id: Id): Promise<TestReport> {
    const report = await actionRequest<BackendTestReport>('testReport.reportDetail', {id})
    return toTestReport(report)
}

/** 更新报告人工结论与备注 */
export async function updateReportConclusion(id: Id, payload: ReportConclusionPayload): Promise<void> {
    await actionRequest<void>('testReport.updateConclusion', {...payload, id})
}

/** 发布报告 */
export async function publishReport(id: Id): Promise<void> {
    await actionRequest<void>('testReport.publish', {id})
}

/** 下载报告导出文件 */
export async function downloadReportExport(id: Id, format: REPORT_EXPORT_FORMAT): Promise<ExportFile> {
    return downloadAction('testReport.export', {target: 'report', id, format})
}

/** 下载动作文件并解析文件名 */
export async function downloadAction(action: string, payload: Record<string, string | number>): Promise<ExportFile> {
    const response = await actionDownload(action, payload)
    const disposition = String(response.headers['content-disposition'] ?? '')
    const encoded = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
    const plain = /filename="?([^";]+)"?/i.exec(disposition)
    const fileName = encoded ? decodeURIComponent(encoded[1]) : plain ? plain[1] : undefined
    return {blob: response.data, fileName}
}

/** 后端报告 → 页面报告 */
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
