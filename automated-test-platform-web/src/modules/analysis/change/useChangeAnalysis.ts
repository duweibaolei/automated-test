/**
 * 变更分析页面状态
 * 职责：承载列表分页、筛选、统计概览、手动发起分析与组合入口；
 * 详情加载、风险调整、回归任务分别下沉到 composables 下的专用组合函数
 *
 * @Author ByDWL
 */
import {TRIGGER_SOURCE} from '@/constants/status'
import {useAnalysisDetail} from './composables/useAnalysisDetail'
import {useRiskAdjust} from './composables/useRiskAdjust'
import {useRegressionTask} from './composables/useRegressionTask'

export function useChangeAnalysis() {
    const auth = useAuthStore()
    const {loading, total, pageNum, pageSize, resetPage, applyPager} = usePagedList(DEFAULT_PAGE_SIZE)

    // 列表状态
    const analyses = ref<ChangeAnalysis[]>([])
    const listError = ref(false)
    const triggerFilter = ref<AnalysisFilter>(FILTER_ALL_VALUE)

    // 仓库与分支筛选
    const repoFilter = ref<Id | undefined>(undefined)
    const branchFilter = ref<string | undefined>(undefined)
    const branchOptions = ref<SelectOption<string>[]>([])
    const branchLoading = ref(false)
    const branchRefreshing = ref(false)

    // 统计概览
    const statistics = ref<ChangeAnalysisStatistics | null>(null)

    // 详情状态与按需加载
    const {selectedId, detail, detailLoading, detailError, selectAnalysis, retryDetail} = useAnalysisDetail()

    // 手动发起分析
    const repoOptions = ref<SelectOption<Id>[]>([])
    const repoError = ref(false)
    const manualModalOpen = ref(false)
    const submitting = ref(false)

    // 列表请求序号，快速切换仓库/分支/触发方式时丢弃旧响应
    let listRequestSeq = 0

    async function loadList(keepSelection = false): Promise<void> {
        const seq = ++listRequestSeq
        loading.value = true
        listError.value = false
        try {
            const result = await pageChangeAnalyses({
                pageNum: pageNum.value,
                pageSize: pageSize.value,
                repoId: repoFilter.value,
                branch: branchFilter.value,
                triggerSource: triggerSourceParam(triggerFilter.value),
            })
            if (seq !== listRequestSeq) {
                return
            }
            analyses.value = result.data
            total.value = result.total
            const first = result.data[0]
            const keepCurrent =
                keepSelection &&
                selectedId.value !== null &&
                detail.value !== null &&
                result.data.some((item) => item.id === selectedId.value)
            if (first && !keepCurrent) {
                void selectAnalysis(first.id)
            } else if (!first) {
                selectedId.value = null
                detail.value = null
                detailError.value = false
            }
        } catch {
            if (seq !== listRequestSeq) {
                return
            }
            analyses.value = []
            total.value = 0
            listError.value = true
            selectedId.value = null
            detail.value = null
        } finally {
            if (seq === listRequestSeq) {
                loading.value = false
            }
        }
    }

    function changePage(page: number, size: number): void {
        applyPager({current: page, pageSize: size})
        void loadList()
    }

    function refresh(): void {
        void loadList(true)
        void loadStatistics()
    }

    // 加载统计概览，筛选口径与列表一致
    async function loadStatistics(): Promise<void> {
        try {
            statistics.value = await getChangeAnalysisStatistics({
                repoId: repoFilter.value,
                branch: branchFilter.value,
                triggerSource: triggerSourceParam(triggerFilter.value),
            })
        } catch {
            statistics.value = null
        }
    }

    // 加载仓库分支选项，切换仓库时清空已选分支
    async function loadBranchOptions(repoId?: Id): Promise<void> {
        branchOptions.value = []
        if (repoId === undefined) {
            return
        }
        branchLoading.value = true
        try {
            const branches = await listRepositoryBranches(repoId)
            branchOptions.value = branches.map((branch) => ({label: branch, value: branch}))
        } catch {
            branchOptions.value = []
        } finally {
            branchLoading.value = false
        }
    }

    // 从远端同步当前仓库分支并刷新下拉选项
    async function refreshBranches(): Promise<void> {
        const repoId = repoFilter.value
        if (repoId === undefined) {
            return
        }
        branchRefreshing.value = true
        try {
            const result = await syncRepositoryBranches(repoId)
            branchOptions.value = result.branches.map((branch) => ({
                label: branch.branchName,
                value: branch.branchName,
            }))
            message.success('分支列表已刷新')
        } catch {
            // 统一错误提示由请求拦截器处理，失败时保留已有选项
        } finally {
            branchRefreshing.value = false
        }
    }

    // 切换仓库筛选
    function changeRepoFilter(repoId?: Id): void {
        repoFilter.value = repoId
        branchFilter.value = undefined
        void loadBranchOptions(repoId)
        resetPage()
        void loadList()
        void loadStatistics()
    }

    // 切换分支筛选
    function changeBranchFilter(branch?: string): void {
        branchFilter.value = branch
        resetPage()
        void loadList()
        void loadStatistics()
    }

    // 风险等级调整，成功后同步重载详情、保留选中的列表与统计概览
    const {riskModalOpen, riskAdjustSubmitting, openRiskAdjust, submitRiskAdjust} = useRiskAdjust(
        selectedId,
        async () => {
            const currentId = selectedId.value
            if (currentId === null) {
                return
            }
            await selectAnalysis(currentId)
            await loadList(true)
            void loadStatistics()
        },
    )

    // 生成回归任务
    const {regressionModalOpen, regressionSubmitting, openRegressionTask, submitRegressionTask} =
        useRegressionTask(selectedId)

    async function loadRepoOptions(): Promise<void> {
        repoError.value = false
        try {
            const result = await pageGitRepositories({
                pageNum: FIRST_PAGE_NUM,
                pageSize: FETCH_ALL_PAGE_SIZE,
                status: NUMERIC_FLAG_TRUE,
            })
            repoOptions.value = result.data.map((item) => ({label: item.repoName, value: item.id}))
        } catch {
            repoOptions.value = []
            repoError.value = true
        }
    }

    async function submitManualAnalysis(form: ManualAnalysisForm): Promise<void> {
        if (form.repoId === undefined) {
            message.warning('请选择 Git 仓库')
            return
        }
        if (!form.branch.trim()) {
            message.warning('请填写分支名')
            return
        }
        submitting.value = true
        try {
            const id = await createChangeAnalysis({
                repoId: form.repoId,
                branch: form.branch.trim(),
                startCommitHash: form.startCommitHash.trim() || undefined,
                endCommitHash: form.endCommitHash.trim() || undefined,
                commitMessage: form.commitMessage.trim() || undefined,
                manualDescription: form.manualDescription.trim() || undefined,
                triggerSource: TRIGGER_SOURCE.MANUAL,
                triggerUserId: auth.currentUser?.userId,
            })
            manualModalOpen.value = false
            message.success('变更分析已发起')
            resetPage()
            await loadList()
            await selectAnalysis(id)
            void loadStatistics()
        } catch {
            // 统一错误提示由请求拦截器处理
        } finally {
            submitting.value = false
        }
    }

    watch(triggerFilter, () => {
        resetPage()
        void loadList()
        void loadStatistics()
    })

    onMounted(() => {
        void loadRepoOptions()
        void loadList()
        void loadStatistics()
    })

    return {
        loading,
        total,
        pageNum,
        pageSize,
        analyses,
        listError,
        triggerFilter,
        repoFilter,
        branchFilter,
        branchOptions,
        branchLoading,
        branchRefreshing,
        statistics,
        selectedId,
        detail,
        detailLoading,
        detailError,
        repoOptions,
        repoError,
        manualModalOpen,
        submitting,
        riskModalOpen,
        riskAdjustSubmitting,
        regressionModalOpen,
        regressionSubmitting,
        selectAnalysis,
        retryDetail,
        changePage,
        refresh,
        changeRepoFilter,
        changeBranchFilter,
        refreshBranches,
        submitManualAnalysis,
        openRiskAdjust,
        submitRiskAdjust,
        openRegressionTask,
        submitRegressionTask,
    }
}
