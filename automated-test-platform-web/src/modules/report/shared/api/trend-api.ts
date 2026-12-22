/**
 * 质量趋势统计、趋势点与导出接口。
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'
import type {REPORT_EXPORT_FORMAT} from '@/constants/report'
import {DEFAULT_TREND_DAYS} from '@/constants/report'
import {percentOf} from '@/utils/format'
import type {BackendQualityTrend} from '../backend-types'
import type {QualityDailyStats, QualityTrendPoint} from '../report-types'
import {downloadAction, type ExportFile} from './report-api'

/** 下载质量趋势导出文件 */
export async function downloadTrendExport(days: number, format: REPORT_EXPORT_FORMAT): Promise<ExportFile> {
    return downloadAction('testReport.export', {target: 'trend', days, format})
}

/** 查询质量趋势（原始日统计，按日期汇总多维度行） */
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

/** 查询质量趋势（页面趋势点） */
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

/** 通过率口径：pass/(pass+fail)，跳过不计入分母 */
function passRateOf(passed: number, failed: number): number {
    return percentOf(passed, passed + failed, 2)
}
