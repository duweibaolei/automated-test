/**
 * 变更分析页面状态
 * 职责：承载列表分页、筛选、详情按需加载、失败态与手动发起分析
 *
 * @Author ByDWL
 */
import {TRIGGER_SOURCE} from '@/constants/status'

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

    // 详情状态
    const selectedId = ref<Id | null>(null)
    const detail = ref<ChangeAnalysisDetail | null>(null)
    const detailLoading = ref(false)
    const detailError = ref(false)

    // 手动发起分析
    const repoOptions = ref<SelectOption<Id>[]>([])
    const repoError = ref(false)
    const manualModalOpen = ref(false)
    const submitting = ref(false)

    // 风险等级调整
    const riskModalOpen = ref(false)
    const riskAdjustSubmitting = ref(false)

    // 生成回归任务
    const regressionModalOpen = ref(false)
    const regressionSubmitting = ref(false)

    // 详情请求序号，避免快速切换时旧响应覆盖新选择
    let detailRequestSeq = 0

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

    async function selectAnalysis(id: Id): Promise<void> {
        selectedId.value = id
        detail.value = null
        detailError.value = false
        detailLoading.value = true
        const seq = ++detailRequestSeq
        try {
            const result = await getChangeAnalysis(id)
            if (seq === detailRequestSeq) {
                detail.value = result
            }
        } catch {
            if (seq === detailRequestSeq) {
                detailError.value = true
            }
        } finally {
            if (seq === detailRequestSeq) {
                detailLoading.value = false
            }
        }
    }

    function retryDetail(): void {
        if (selectedId.value !== null) {
            void selectAnalysis(selectedId.value)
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

    function openRiskAdjust(): void {
        if (selectedId.value !== null) {
            riskModalOpen.value = true
        }
    }

    async function submitRiskAdjust(form: RiskAdjustForm): Promise<boolean> {
        if (selectedId.value === null || form.riskLevelManual === undefined) {
            return false
        }
        riskAdjustSubmitting.value = true
        try {
            await adjustRiskLevel(selectedId.value, {
                riskLevelManual: form.riskLevelManual,
                riskAdjustReason: form.riskAdjustReason.trim() || undefined,
            })
            riskModalOpen.value = false
            message.success('风险等级已更新')
            await selectAnalysis(selectedId.value)
            await loadList(true)
            void loadStatistics()
            return true
        } catch {
            // 统一错误提示由请求拦截器处理
            return false
        } finally {
            riskAdjustSubmitting.value = false
        }
    }

    // 打开生成回归任务弹窗
    function openRegressionTask(): void {
        if (selectedId.value !== null) {
            regressionModalOpen.value = true
        }
    }

    /**
     * 按当前分析圈选用例生成待执行回归任务
     *
     * @param taskName 任务名称，留空时后端使用默认名称
     * @return 是否创建成功
     */
    async function submitRegressionTask(taskName: string): Promise<boolean> {
        if (selectedId.value === null) {
            return false
        }
        regressionSubmitting.value = true
        try {
            await createRegressionTask(selectedId.value, {
                taskName: taskName.trim() || undefined,
            })
            regressionModalOpen.value = false
            message.success('回归任务已创建，可在任务中心查看')
            return true
        } catch {
            // 统一错误提示由请求拦截器处理
            return false
        } finally {
            regressionSubmitting.value = false
        }
    }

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
