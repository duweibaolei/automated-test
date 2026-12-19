/**
 * 质量报告中心页面状态
 * 职责：串联报告分页、报告详情、失败用例、缺陷闭环、链路与变更质量下钻的真实接口
 *
 * @Author ByDWL
 */
import {
    analyzeFailedCaseRootCause as analyzeRootCauseApi,
    closeDefect as closeDefectApi,
    createDefect as createDefectApi,
    deleteDefect as deleteDefectApi,
    markFailedCase as markFailedCaseApi,
    pageDefects as pageDefectsApi,
    reopenDefect as reopenDefectApi,
    resolveDefect as resolveDefectApi,
    updateDefect as updateDefectApi,
} from './api'
import {ROUTE_QUERY_KEYS} from '@/constants/route'
import type {ReportExportFormat} from '@/constants/report'
import {
    DEFAULT_TREND_DAYS,
    REPORT_EXPORT_EXTENSION,
    REPORT_EXPORT_FORMAT,
    TREND_RANGE,
    TREND_RANGE_DAYS,
} from '@/constants/report'
import type {PassRateTrendPoint, TrendRange} from './config'

export function useReportCenter() {
    const route = useRoute()

    // 报告状态
    const currentReport = ref<TestReport | null>(null)
    // 同一任务的多份报告（按执行次数，最新在前）
    const reportOptions = ref<TestReport[]>([])
    const reportTotal = ref(0)
    const reportLoading = ref(false)
    const reportError = ref('')
    const failedCases = ref<FailedCaseDetail[]>([])
    // 缺陷列表
    const defects = ref<DefectRecord[]>([])
    // 链路分析（报告级持久化统计）
    const linkItems = ref<LinkAnalysisItem[]>([])
    const linkOverview = ref<LinkOverview>({total: 0, healthy: 0, risk: 0, abnormal: 0})
    // 变更质量（用例粒度持久化统计）
    const changeItems = ref<ChangeQualityItem[]>([])
    const changeOverview = ref<ChangeQualityOverview>({
        analysisTotal: 0,
        changedLines: 0,
        avgPassRate: 0,
        newDefects: 0,
    })

    // 报告概览
    const reportOverview = computed<ReportOverview>(() => ({
        todayReports: reportTotal.value,
        passRate: currentReport.value?.passRate ?? 0,
        openDefects: 0,
        publishedReports: currentReport.value?.status === REPORT_STATUS.PUBLISHED ? 1 : 0,
    }))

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

    // 加载当前报告（第一页第一条），支持 taskId / reportId 路由跳转
    async function loadReport(): Promise<void> {
        reportLoading.value = true
        reportError.value = ''
        try {
            const taskIdQuery = route.query[ROUTE_QUERY_KEYS.TASK_ID]
            const reportIdQuery = route.query[ROUTE_QUERY_KEYS.REPORT_ID]
            const taskId = typeof taskIdQuery === 'string' ? taskIdQuery : undefined
            const reportId = typeof reportIdQuery === 'string' ? reportIdQuery : undefined
            if (reportId) {
                reportTotal.value = 1
                reportOptions.value = []
                await applyReport(await getReport(reportId))
                return
            }
            const page = await pageReports({pageNum: FIRST_PAGE_NUM, pageSize: FETCH_SINGLE_PAGE_SIZE, taskId})
            reportTotal.value = page.total
            if (page.data.length === 0) {
                reportOptions.value = []
                clearReportDetail()
                return
            }
            if (taskId) {
                const history = await pageReports({pageNum: FIRST_PAGE_NUM, pageSize: RECENT_HISTORY_PAGE_SIZE, taskId})
                reportOptions.value = history.data
            } else {
                reportOptions.value = []
            }
            await applyReport(await getReport(page.data[0].id))
        } catch {
            clearReportDetail()
            reportOptions.value = []
            reportTotal.value = 0
            reportError.value = '报告加载失败'
        } finally {
            reportLoading.value = false
        }
    }

    // 清空当前报告及其明细
    function clearReportDetail(): void {
        currentReport.value = null
        failedCases.value = []
        defects.value = []
        linkItems.value = []
        changeItems.value = []
    }

    // 切换当前任务的某份报告
    async function selectReport(reportId: Id): Promise<void> {
        if (currentReport.value?.id === reportId) {
            return
        }
        reportLoading.value = true
        try {
            await applyReport(await getReport(reportId))
        } catch {
            reportError.value = '报告加载失败'
        } finally {
            reportLoading.value = false
        }
    }

    // 应用报告及其失败用例、缺陷与下钻数据
    async function applyReport(report: TestReport): Promise<void> {
        currentReport.value = report
        try {
            failedCases.value = await listFailedCases(report.id)
        } catch {
            failedCases.value = []
        }
        await loadDefects(report.id)
        await loadDrilldown(report.id)
    }

    // 加载当前报告的缺陷列表
    async function loadDefects(reportId: Id): Promise<void> {
        try {
            const page = await pageDefectsApi({reportId, pageNum: FIRST_PAGE_NUM, pageSize: RECENT_HISTORY_PAGE_SIZE})
            defects.value = page.data
        } catch {
            defects.value = []
        }
    }

    // 刷新当前报告的缺陷列表
    async function refreshDefects(): Promise<void> {
        if (!currentReport.value) {
            defects.value = []
            return
        }
        await loadDefects(currentReport.value.id)
    }

    // 加载链路分析
    async function loadLinkAnalysis(reportId: Id): Promise<void> {
        try {
            const result = await getLinkAnalysis(reportId)
            linkItems.value = result.items
            linkOverview.value = result.overview
        } catch {
            linkItems.value = []
            linkOverview.value = {total: 0, healthy: 0, risk: 0, abnormal: 0}
        }
    }

    // 加载变更质量
    async function loadChangeQuality(reportId: Id): Promise<void> {
        try {
            const result = await getChangeQuality(reportId)
            changeItems.value = result.items
            changeOverview.value = result.overview
        } catch {
            changeItems.value = []
            changeOverview.value = {analysisTotal: 0, changedLines: 0, avgPassRate: 0, newDefects: 0}
        }
    }

    // 加载链路与变更质量下钻数据
    async function loadDrilldown(reportId: Id): Promise<void> {
        await Promise.all([loadLinkAnalysis(reportId), loadChangeQuality(reportId)])
    }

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

    // 报告写操作状态
    const noteModalOpen = ref(false)
    const reportActionLoading = ref(false)
    const exportLoading = ref(false)

    // 打具备注编辑弹窗
    function openNoteModal(): void {
        noteModalOpen.value = true
    }

    // 保存报告备注
    async function submitNote(payload: ReportConclusionPayload): Promise<void> {
        if (!currentReport.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await updateReportConclusion(currentReport.value.id, payload)
            message.success('备注已保存')
            noteModalOpen.value = false
            await loadReport()
        } catch {
            // 失败提示由请求层统一弹出，页面不再重复提示
        } finally {
            reportActionLoading.value = false
        }
    }

    // 发布当前报告
    async function publishCurrentReport(): Promise<void> {
        if (!currentReport.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await publishReport(currentReport.value.id)
            message.success('报告已发布')
            await loadReport()
        } catch {
            // 失败提示由请求层统一弹出，页面不再重复提示
        } finally {
            reportActionLoading.value = false
        }
    }

    // 导出当前报告
    async function exportCurrentReport(format: ReportExportFormat): Promise<void> {
        if (!currentReport.value) {
            message.info('暂无可导出的报告')
            return
        }
        exportLoading.value = true
        try {
            const file = await downloadReportExport(currentReport.value.id, format)
            const extension = REPORT_EXPORT_EXTENSION[format]
            downloadBlob(file.blob, file.fileName ?? `${currentReport.value.reportNo}-report.${extension}`)
            message.success('报告已导出')
        } catch {
            // 下载失败提示由请求层统一弹出，页面不再重复提示
        } finally {
            exportLoading.value = false
        }
    }

    // 导出质量趋势
    async function exportTrendFile(format: ReportExportFormat): Promise<void> {
        exportLoading.value = true
        try {
            const file = await downloadTrendExport(trendDays.value, format)
            const extension = REPORT_EXPORT_EXTENSION[format]
            downloadBlob(file.blob, file.fileName ?? `quality-trend-${trendDays.value}d.${extension}`)
            message.success('趋势数据已导出')
        } catch {
            message.error('趋势数据导出失败')
        } finally {
            exportLoading.value = false
        }
    }

    // 导出质量趋势 CSV
    function exportTrendCsv(): void {
        void exportTrendFile(REPORT_EXPORT_FORMAT.CSV)
    }

    onMounted(() => {
        void loadReport()
        void loadTrend()
    })

    // 深链参数变化时重新加载报告（如两个 ?taskId= 之间前进/后退）
    watch(
        () => [route.query[ROUTE_QUERY_KEYS.TASK_ID], route.query[ROUTE_QUERY_KEYS.REPORT_ID]],
        () => {
            void loadReport()
        },
    )

    // 弹窗状态
    const markModalOpen = ref(false)
    const markTarget = ref<FailedCaseDetail | null>(null)
    const createDefectOpen = ref(false)
    const defectCaseNo = ref<string>()
    const defectEditTarget = ref<DefectRecord | null>(null)
    const flowModalOpen = ref(false)
    const flowTarget = ref<DefectRecord | null>(null)

    function openMarkModal(item: FailedCaseDetail): void {
        markTarget.value = item
        markModalOpen.value = true
    }

    // 标记失败原因
    async function submitMark(form: MarkFailureForm): Promise<void> {
        if (!currentReport.value || !markTarget.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await markFailedCaseApi(currentReport.value.id, markTarget.value.executionId, {
                failureReason: form.reason,
                description: form.remark,
            })
            message.success('失败原因已标记')
            markModalOpen.value = false
            failedCases.value = await listFailedCases(currentReport.value.id)
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 触发 AI 根因分析
    async function analyzeRootCause(item: FailedCaseDetail): Promise<void> {
        if (!currentReport.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await analyzeRootCauseApi(currentReport.value.id, item.executionId)
            message.success('AI 根因分析完成')
            failedCases.value = await listFailedCases(currentReport.value.id)
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 打开缺陷录入弹窗
    function openDefectModal(caseNo?: string): void {
        defectCaseNo.value = caseNo
        defectEditTarget.value = null
        createDefectOpen.value = true
    }

    // 打开缺陷编辑弹窗
    function openDefectEdit(item: DefectRecord): void {
        defectEditTarget.value = item
        defectCaseNo.value = item.caseNo
        createDefectOpen.value = true
    }

    // 录入缺陷
    async function submitDefect(form: CreateDefectForm): Promise<void> {
        reportActionLoading.value = true
        try {
            const matched = failedCases.value.find((item) => item.caseNo === form.caseNo)
            await createDefectApi({
                defectTitle: form.title,
                severity: form.severity,
                description: form.description,
                caseId: matched?.caseId,
                executionId: matched?.executionId,
                reportId: currentReport.value?.id,
            })
            message.success('缺陷已录入')
            createDefectOpen.value = false
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 编辑缺陷
    async function submitDefectEdit(form: CreateDefectForm): Promise<void> {
        if (!defectEditTarget.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await updateDefectApi(defectEditTarget.value.id, {
                defectTitle: form.title,
                severity: form.severity,
                description: form.description,
            })
            message.success('缺陷已更新')
            createDefectOpen.value = false
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 打开缺陷流转弹窗
    function openFlowModal(item?: DefectRecord): void {
        if (!item) {
            return
        }
        flowTarget.value = item
        flowModalOpen.value = true
    }

    // 解决缺陷
    async function submitFlow(): Promise<void> {
        if (!flowTarget.value) {
            return
        }
        reportActionLoading.value = true
        try {
            await resolveDefectApi(flowTarget.value.id)
            message.success('缺陷已标记为已解决')
            flowModalOpen.value = false
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        } finally {
            reportActionLoading.value = false
        }
    }

    // 关闭缺陷
    async function closeDefect(item?: DefectRecord): Promise<void> {
        if (!item) {
            return
        }
        try {
            await closeDefectApi(item.id)
            message.success('缺陷已关闭')
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        }
    }

    // 重新打开缺陷
    async function reopenDefect(item?: DefectRecord): Promise<void> {
        if (!item) {
            return
        }
        try {
            await reopenDefectApi(item.id)
            message.success('缺陷已重新打开')
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        }
    }

    // 删除缺陷
    async function removeDefect(item?: DefectRecord): Promise<void> {
        if (!item) {
            return
        }
        try {
            await deleteDefectApi(item.id)
            message.success('缺陷已删除')
            await refreshDefects()
        } catch {
            /* 统一错误提示由请求层输出 */
        }
    }

    return {
        currentReport,
        reportOptions,
        reportTotal,
        reportLoading,
        reportError,
        reportOverview,
        failedCases,
        defects,
        linkItems,
        linkOverview,
        changeItems,
        changeOverview,
        trendPoints,
        trendRange,
        trendDays,
        trendLoading,
        passRateTrend,
        trendOverview,
        sourceDistribution,
        loadReport,
        selectReport,
        loadTrend,
        noteModalOpen,
        reportActionLoading,
        exportLoading,
        openNoteModal,
        submitNote,
        publishCurrentReport,
        exportCurrentReport,
        exportTrendFile,
        exportTrendCsv,
        markModalOpen,
        markTarget,
        createDefectOpen,
        defectCaseNo,
        defectEditTarget,
        flowModalOpen,
        flowTarget,
        openMarkModal,
        submitMark,
        analyzeRootCause,
        openDefectModal,
        openDefectEdit,
        submitDefect,
        submitDefectEdit,
        openFlowModal,
        submitFlow,
        closeDefect,
        reopenDefect,
        removeDefect,
    }
}
