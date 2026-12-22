/**
 * 报告概览、详情、下钻与导出状态
 * 职责：串联报告分页/深链加载、报告详情、链路与变更质量下钻、备注发布及报告/趋势导出
 *
 * @Author ByDWL
 */
import {REPORT_EXPORT_EXTENSION, REPORT_EXPORT_FORMAT} from '@/constants/report'
import {ROUTE_QUERY_KEYS} from '@/constants/route'
import type {ComputedRef, Ref} from 'vue'
import type {RouteLocationNormalizedLoaded} from 'vue-router'

/** 报告概览模块依赖的共享状态与编排回调 */
export interface ReportOverviewDeps {
    // 当前路由，用于读取 taskId/reportId 深链参数
    route: RouteLocationNormalizedLoaded
    // 当前报告（跨模块共享）
    currentReport: Ref<TestReport | null>
    // 报告失败用例，应用报告时填充、清空报告时清空
    failedCases: Ref<FailedCaseDetail[]>
    // 缺陷列表，清空报告时一并清空
    defects: Ref<DefectRecord[]>
    // 报告写操作统一加载态
    reportActionLoading: Ref<boolean>
    // 按报告 ID 加载缺陷列表的工作流回调
    loadDefects: (reportId: Id) => Promise<void>
    // 当前趋势统计天数，趋势导出复用同一口径
    trendDays: ComputedRef<number>
}

export function useReportOverview(deps: ReportOverviewDeps) {
    const {route, currentReport, failedCases, defects, reportActionLoading, loadDefects, trendDays} = deps

    // 报告分页与加载状态
    const reportOptions = ref<TestReport[]>([])
    const reportTotal = ref(0)
    const reportLoading = ref(false)
    const reportError = ref('')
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

    // 备注弹窗与导出加载状态
    const noteModalOpen = ref(false)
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
    async function exportCurrentReport(format: REPORT_EXPORT_FORMAT): Promise<void> {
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
    async function exportTrendFile(format: REPORT_EXPORT_FORMAT): Promise<void> {
        exportLoading.value = true
        try {
            const file = await downloadTrendExport(trendDays.value, format)
            const extension = REPORT_EXPORT_EXTENSION[format]
            downloadBlob(file.blob, file.fileName ?? `quality-trend-${trendDays.value}d.${extension}`)
            message.success('趋势数据已导出')
        } catch {
            // 失败提示由请求层统一弹出，页面不再重复提示
        } finally {
            exportLoading.value = false
        }
    }

    // 导出质量趋势 CSV
    function exportTrendCsv(): void {
        void exportTrendFile(REPORT_EXPORT_FORMAT.CSV)
    }

    return {
        reportOptions,
        reportTotal,
        reportLoading,
        reportError,
        reportOverview,
        linkItems,
        linkOverview,
        changeItems,
        changeOverview,
        noteModalOpen,
        exportLoading,
        loadReport,
        selectReport,
        openNoteModal,
        submitNote,
        publishCurrentReport,
        exportCurrentReport,
        exportTrendFile,
        exportTrendCsv,
    }
}
