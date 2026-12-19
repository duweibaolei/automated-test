/**
 * 受影响用例列表状态
 * 职责：按当前分析加载受影响用例分页，承载影响类型与处理状态筛选
 *
 * @Author ByDWL
 */
export function useAffectedCases(selectedId: Ref<Id | null>) {
    const {loading, total, pageNum, pageSize, resetPage, applyPager} = usePagedList(DEFAULT_PAGE_SIZE)

    const cases = ref<AffectedCase[]>([])
    const error = ref(false)
    const affectedTypeFilter = ref<'all' | AffectedType>(FILTER_ALL_VALUE)
    const handlingStatusFilter = ref<'all' | HandlingStatus>(FILTER_ALL_VALUE)

    let requestSeq = 0

    async function load(): Promise<void> {
        const analysisId = selectedId.value
        if (analysisId === null) {
            cases.value = []
            total.value = 0
            error.value = false
            return
        }
        loading.value = true
        error.value = false
        const seq = ++requestSeq
        try {
            const result = await pageAffectedCases(analysisId, {
                pageNum: pageNum.value,
                pageSize: pageSize.value,
                affectedType: affectedTypeParam(affectedTypeFilter.value),
                handlingStatus: handlingStatusParam(handlingStatusFilter.value),
            })
            if (seq === requestSeq) {
                cases.value = result.data
                total.value = result.total
            }
        } catch {
            if (seq === requestSeq) {
                cases.value = []
                total.value = 0
                error.value = true
            }
        } finally {
            if (seq === requestSeq) {
                loading.value = false
            }
        }
    }

    function changePage(page: number, size: number): void {
        applyPager({current: page, pageSize: size})
        void load()
    }

    function refresh(): void {
        void load()
    }

    watch(selectedId, () => {
        resetPage()
        void load()
    })

    watch([affectedTypeFilter, handlingStatusFilter], () => {
        resetPage()
        void load()
    })

    return {
        loading,
        total,
        pageNum,
        pageSize,
        cases,
        error,
        affectedTypeFilter,
        handlingStatusFilter,
        changePage,
        refresh,
    }
}
