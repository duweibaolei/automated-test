/**
 * 质量报告中心页面状态入口
 * 职责：唯一创建跨子模块共享的当前报告、失败用例、缺陷与写操作加载态，
 * 组合报告概览、质量趋势、失败标记与缺陷工作流，编排挂载加载顺序与深链重载
 *
 * @Author ByDWL
 */
import {ROUTE_QUERY_KEYS} from '@/constants/route'
import {useDefectWorkflow} from './composables/useDefectWorkflow'
import {useFailedCaseMark} from './composables/useFailedCaseMark'
import {useQualityTrend} from './composables/useQualityTrend'
import {useReportOverview} from './composables/useReportOverview'

export function useReportCenter() {
    const route = useRoute()

    // 跨子模块共享状态只在此创建一次，各子模块通过引用读写同一批状态
    const currentReport = ref<TestReport | null>(null)
    const failedCases = ref<FailedCaseDetail[]>([])
    const defects = ref<DefectRecord[]>([])
    const reportActionLoading = ref(false)

    // 质量趋势：范围、趋势点与派生统计，趋势范围监听在其内部注册
    const trend = useQualityTrend()

    // 缺陷闭环：缺陷加载器注入报告概览的详情编排，保证刷新同一缺陷列表
    const defectWorkflow = useDefectWorkflow({
        currentReport,
        failedCases,
        defects,
        reportActionLoading,
    })

    // 失败原因标记与 AI 根因分析，完成后刷新共享失败用例列表
    const failedCaseMark = useFailedCaseMark({
        currentReport,
        failedCases,
        reportActionLoading,
    })

    // 报告概览、详情、下钻、备注发布与导出，复用缺陷加载器与趋势天数
    const overview = useReportOverview({
        route,
        currentReport,
        failedCases,
        defects,
        reportActionLoading,
        loadDefects: defectWorkflow.loadDefects,
        trendDays: trend.trendDays,
    })

    onMounted(() => {
        void overview.loadReport()
        void trend.loadTrend()
    })

    // 深链参数变化时重新加载报告（如两个 ?taskId= 之间前进/后退）
    watch(
        () => [route.query[ROUTE_QUERY_KEYS.TASK_ID], route.query[ROUTE_QUERY_KEYS.REPORT_ID]],
        () => {
            void overview.loadReport()
        },
    )

    return {
        currentReport,
        reportOptions: overview.reportOptions,
        reportTotal: overview.reportTotal,
        reportLoading: overview.reportLoading,
        reportError: overview.reportError,
        reportOverview: overview.reportOverview,
        failedCases,
        defects,
        linkItems: overview.linkItems,
        linkOverview: overview.linkOverview,
        changeItems: overview.changeItems,
        changeOverview: overview.changeOverview,
        trendPoints: trend.trendPoints,
        trendRange: trend.trendRange,
        trendDays: trend.trendDays,
        trendLoading: trend.trendLoading,
        passRateTrend: trend.passRateTrend,
        trendOverview: trend.trendOverview,
        sourceDistribution: trend.sourceDistribution,
        loadReport: overview.loadReport,
        selectReport: overview.selectReport,
        loadTrend: trend.loadTrend,
        noteModalOpen: overview.noteModalOpen,
        reportActionLoading,
        exportLoading: overview.exportLoading,
        openNoteModal: overview.openNoteModal,
        submitNote: overview.submitNote,
        publishCurrentReport: overview.publishCurrentReport,
        exportCurrentReport: overview.exportCurrentReport,
        exportTrendFile: overview.exportTrendFile,
        exportTrendCsv: overview.exportTrendCsv,
        markModalOpen: failedCaseMark.markModalOpen,
        markTarget: failedCaseMark.markTarget,
        createDefectOpen: defectWorkflow.createDefectOpen,
        defectCaseNo: defectWorkflow.defectCaseNo,
        defectEditTarget: defectWorkflow.defectEditTarget,
        flowModalOpen: defectWorkflow.flowModalOpen,
        flowTarget: defectWorkflow.flowTarget,
        openMarkModal: failedCaseMark.openMarkModal,
        submitMark: failedCaseMark.submitMark,
        analyzeRootCause: failedCaseMark.analyzeRootCause,
        openDefectModal: defectWorkflow.openDefectModal,
        openDefectEdit: defectWorkflow.openDefectEdit,
        submitDefect: defectWorkflow.submitDefect,
        submitDefectEdit: defectWorkflow.submitDefectEdit,
        openFlowModal: defectWorkflow.openFlowModal,
        submitFlow: defectWorkflow.submitFlow,
        closeDefect: defectWorkflow.closeDefect,
        reopenDefect: defectWorkflow.reopenDefect,
        removeDefect: defectWorkflow.removeDefect,
    }
}
