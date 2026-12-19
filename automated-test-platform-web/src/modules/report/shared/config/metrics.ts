/**
 * 质量报告中心指标与 SLA 判定
 *
 * @Author ByDWL
 */

// 自动化率百分比
export function automationRateOf(item: QualityTrendPoint): string {
    if (item.executedCases <= 0) {
        return '-'
    }
    return formatPercent((item.autoCases / item.executedCases) * 100)
}

// SLA 判定阈值
const SLA_THRESHOLDS = {
    passRate: 90,
    defectDensity: 5,
    automationRate: 80,
} as const

// 构造 SLA 指标
export function buildSlaIndicators(overview: TrendOverview): SlaIndicator[] {
    const density = overview.executedCases > 0 ? (overview.newDefects / overview.executedCases) * 1000 : 0
    return [
        {
            label: `通过率 ≥ ${SLA_THRESHOLDS.passRate}%`,
            value: formatPercent(overview.avgPassRate),
            status: overview.avgPassRate >= SLA_THRESHOLDS.passRate ? 'pass' : 'fail',
        },
        {
            label: `缺陷密度 ≤ ${SLA_THRESHOLDS.defectDensity}/千`,
            value: `${formatFixed(density, 1)}/千`,
            status: density <= SLA_THRESHOLDS.defectDensity ? 'pass' : 'warn',
        },
        {
            label: `自动化率 ≥ ${SLA_THRESHOLDS.automationRate}%`,
            value: formatPercent(overview.automationRate),
            status: overview.automationRate >= SLA_THRESHOLDS.automationRate ? 'pass' : 'fail',
        },
    ]
}
