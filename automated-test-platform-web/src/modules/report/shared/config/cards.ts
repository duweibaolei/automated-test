/**
 * 质量报告中心统计卡与信息行构造
 *
 * @Author ByDWL
 */
import {PASS_RATE_THRESHOLDS} from '@/constants/report'
import {TRIGGER_SOURCE} from '@/constants/status'

// 构造报告概览统计卡
export function buildReportCards(report: TestReport): StatCardItem[] {
    const total = report.totalCount
    const avgSeconds = total > 0 ? report.durationMs / 1000 / total : 0
    return [
        {
            label: '总用例数',
            value: report.totalCount,
            extra: `跳过 ${report.skippedCount} 条`,
        },
        {
            label: '通过',
            value: report.passedCount,
            extra: formatPercent(report.passRate),
        },
        {
            label: '失败',
            value: report.failedCount,
            extra: formatPercent(total > 0 ? (report.failedCount / total) * 100 : 0),
        },
        {
            label: '执行耗时',
            value: formatDuration(report.durationMs),
            extra: `平均 ${formatFixed(avgSeconds, 1)}s/用例`,
        },
    ]
}

// 构造报告信息行
export function buildReportInfo(report: TestReport): InfoRow[] {
    return [
        {label: '报告 ID', value: report.reportNo},
        {label: '关联任务', value: formatText(report.taskName)},
        {label: '报告类型', value: metaOf(REPORT_TYPE_META, report.reportType).label},
        {label: '触发方式', value: report.triggerSource === TRIGGER_SOURCE.AUTO ? '自动触发' : '手动触发'},
        {label: '执行时间', value: `${formatDateTime(report.createdAt)} 起`},
    ]
}

// 构造链路概览统计卡
export function buildLinkOverviewCards(overview: LinkOverview): StatCardItem[] {
    return [
        {label: '链路总数', value: overview.total},
        {label: `健康链路 (≥${PASS_RATE_THRESHOLDS.healthy}%)`, value: overview.healthy},
        {
            label: `风险链路 (${PASS_RATE_THRESHOLDS.risk}-${PASS_RATE_THRESHOLDS.healthy}%)`,
            value: overview.risk,
        },
        {label: `异常链路 (<${PASS_RATE_THRESHOLDS.risk}%)`, value: overview.abnormal},
    ]
}

// 构造变更质量统计卡
export function buildChangeQualityCards(overview: ChangeQualityOverview): StatCardItem[] {
    return [
        {label: '变更分析总数', value: overview.analysisTotal},
        {label: '累计变更代码行', value: formatNumber(overview.changedLines)},
        {label: '平均通过率', value: formatPercent(overview.avgPassRate)},
        {label: '累计新增缺陷', value: overview.newDefects},
    ]
}

// 构造趋势统计卡
export function buildTrendCards(overview: TrendOverview): StatCardItem[] {
    return [
        {label: '累计执行用例', value: formatNumber(overview.executedCases), extra: overview.executedDelta},
        {label: '平均通过率', value: formatPercent(overview.avgPassRate), extra: overview.passRateDelta},
        {label: '新增缺陷', value: overview.newDefects, extra: overview.defectDensity},
        {label: '自动化率', value: formatPercent(overview.automationRate), extra: overview.automationDelta},
        {label: '平均执行时长', value: overview.avgDuration, extra: overview.durationDelta},
    ]
}
