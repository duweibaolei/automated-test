/**
 * 风险评估列表状态
 * 职责：承载风险评估分页、筛选与失败态，数据全部来自后端
 *
 * @Author ByDWL
 */
export function useRiskAssessment() {
    const {loading, total, pageNum, pageSize, resetPage, applyPager} = usePagedList(RISK_PAGE_SIZE)

    const assessments = ref<RiskAssessment[]>([])
    const error = ref(false)
    const repoId = ref<Id | undefined>()
    const branch = ref('')
    const riskLevelFilter = ref<'all' | RiskLevel>(FILTER_ALL_VALUE)

    let requestSeq = 0

    async function load(): Promise<void> {
        loading.value = true
        error.value = false
        const seq = ++requestSeq
        try {
            const result = await pageRiskAssessments({
                pageNum: pageNum.value,
                pageSize: pageSize.value,
                repoId: repoId.value,
                branch: branch.value.trim() || undefined,
                riskLevel: riskLevelParam(riskLevelFilter.value),
            })
            if (seq === requestSeq) {
                assessments.value = result.data
                total.value = result.total
            }
        } catch {
            if (seq === requestSeq) {
                assessments.value = []
                total.value = 0
                error.value = true
            }
        } finally {
            if (seq === requestSeq) {
                loading.value = false
            }
        }
    }

    function search(): void {
        resetPage()
        void load()
    }

    function reset(): void {
        repoId.value = undefined
        branch.value = ''
        riskLevelFilter.value = FILTER_ALL_VALUE
        search()
    }

    function changePage(page: number, size: number): void {
        applyPager({current: page, pageSize: size})
        void load()
    }

    function refresh(): void {
        void load()
    }

    onMounted(() => {
        void load()
    })

    return {
        loading,
        total,
        pageNum,
        pageSize,
        assessments,
        error,
        repoId,
        branch,
        riskLevelFilter,
        search,
        reset,
        changePage,
        refresh,
    }
}
