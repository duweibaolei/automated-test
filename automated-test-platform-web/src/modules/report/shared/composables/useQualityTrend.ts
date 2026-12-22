/**
 * 质量趋势状态
 * 职责：维护趋势范围、趋势点与通过率/概览/来源分布派生数据，并加载质量趋势
 *
 * @Author ByDWL
 */
import {DEFAULT_TREND_DAYS, TREND_RANGE, TREND_RANGE_DAYS} from '@/constants/report'
import type {PassRateTrendPoint, TrendRange} from '../config'

export function useQualityTrend() {
    // 趋势状态
    const trendPoints = ref<QualityTrendPoint[]>([])
    const trendRange = ref<TrendRange>(TREND_RANGE.DAYS_30)
    const trendLoading = ref(false)

    const trendDays = computed(() =>
        trendRange.value === TREND_RANGE.CUSTOM ? DEFAULT_TREND_DAYS : TREND_RANGE_DAYS[trendRange.value],
    )

    const passRateTrend = computed<PassRateTrendPoint[]>(() =>
        trendPoints.value.map((point) => ({
            date: point.statDate.slice(5),
            passRate: point.passRate,
            executed: point.executedCases,
        })),
    )

    const trendOverview = computed<TrendOverview>(() => {
        const points = trendPoints.value
        const executedCases = points.reduce((sum, point) => sum + point.executedCases, 0)
        const autoCases = points.reduce((sum, point) => sum + point.autoCases, 0)
        const newDefects = points.reduce((sum, point) => sum + point.newDefects, 0)
        const weightedPassRate =
            executedCases > 0
                ? points.reduce((sum, point) => sum + point.passRate * point.executedCases, 0) / executedCases
                : 0
        const density = executedCases > 0 ? (newDefects / executedCases) * 1000 : 0
        return {
            executedCases,
            executedDelta: `${points.length} 天累计`,
            avgPassRate: Number(weightedPassRate.toFixed(1)),
            passRateDelta: '—',
            newDefects,
            defectDensity: `${points.length} 天内 · ${formatFixed(density, 1)}/千用例`,
            automationRate: percentOf(autoCases, executedCases),
            automationDelta: '—',
            avgDuration: '-',
            durationDelta: '—',
        }
    })

    const sourceDistribution = computed<CaseSourceDistribution[]>(() => {
        const auto = trendPoints.value.reduce((sum, point) => sum + point.autoCases, 0)
        const manual = trendPoints.value.reduce((sum, point) => sum + point.manualCases, 0)
        const hybrid = trendPoints.value.reduce((sum, point) => sum + point.hybridCases, 0)
        return [
            {name: 'Auto', value: auto},
            {name: 'Manual', value: manual},
            {name: 'Hybrid', value: hybrid},
        ]
    })

    // 加载质量趋势
    async function loadTrend(): Promise<void> {
        trendLoading.value = true
        try {
            trendPoints.value = await listQualityTrendPoints(trendDays.value)
        } catch {
            trendPoints.value = []
        } finally {
            trendLoading.value = false
        }
    }

    watch(trendRange, () => {
        void loadTrend()
    })

    return {
        trendPoints,
        trendRange,
        trendLoading,
        trendDays,
        passRateTrend,
        trendOverview,
        sourceDistribution,
        loadTrend,
    }
}
