/**
 * 分页列表脚手架
 * 职责：统一维护分页状态、加载态、结果写入与查询事件。
 * 请求参数、首屏时机、失败清空和异常传播仍由调用方决定
 *
 * @Author ByDWL
 */
interface PagedListOptions<Row> {
    // 每页条数，默认使用全局分页常量
    initialPageSize?: number
    // 分页请求，接收当前页码与每页条数
    request: (pageNum: number, pageSize: number) => Promise<PageResult<Row>>
    // 请求失败后是否清空 rows 与 total，默认保留旧数据
    clearOnError?: boolean
    // 请求失败后的业务回调，例如额外错误提示
    onError?: (error: unknown) => void
    // 是否继续抛出请求异常，默认由 execute 捕获并忽略
    throwOnError?: boolean
}

export function usePagedList(initialPageSize?: number) {
    const loading = ref(false)
    const total = ref(0)
    const pageNum = ref(FIRST_PAGE_NUM)
    const pageSize = ref(initialPageSize ?? DEFAULT_PAGE_SIZE)

    const pagination = computed<TablePaginationConfig>(() => ({
        current: pageNum.value,
        pageSize: pageSize.value,
        total: total.value,
        showSizeChanger: true,
        showTotal: (count: number) => `共 ${count} 条`,
    }))

    function resetPage(): void {
        pageNum.value = FIRST_PAGE_NUM
    }

    function applyPager(pager: TablePaginationConfig): void {
        pageNum.value = pager.current ?? FIRST_PAGE_NUM
        pageSize.value = pager.pageSize ?? initialPageSize ?? DEFAULT_PAGE_SIZE
    }

    return {loading, total, pageNum, pageSize, pagination, resetPage, applyPager}
}

export function usePagedListQuery<Row extends object>(options: PagedListOptions<Row>) {
    const pager = usePagedList(options.initialPageSize)
    const rows = ref<Row[]>([]) as Ref<Row[]>
    let requestSeq = 0

    async function execute(): Promise<void> {
        const currentSeq = ++requestSeq
        const requestPageNum = pager.pageNum.value
        const requestPageSize = pager.pageSize.value
        pager.loading.value = true
        try {
            const result = await options.request(requestPageNum, requestPageSize)
            if (currentSeq !== requestSeq) {
                return
            }
            rows.value = result.data
            pager.total.value = result.total
        } catch (error) {
            if (currentSeq !== requestSeq) {
                return
            }
            if (options.clearOnError) {
                rows.value = []
                pager.total.value = 0
            }
            options.onError?.(error)
            if (options.throwOnError) {
                throw error
            }
        } finally {
            if (currentSeq === requestSeq) {
                pager.loading.value = false
            }
        }
    }

    async function search(): Promise<void> {
        pager.resetPage()
        await execute()
    }

    async function refresh(): Promise<void> {
        await execute()
    }

    async function handleTableChange(nextPager: TablePaginationConfig): Promise<void> {
        pager.applyPager(nextPager)
        await execute()
    }

    async function handlePageChange(page: number, size: number): Promise<void> {
        pager.pageNum.value = page
        pager.pageSize.value = size
        await execute()
    }

    return {
        ...pager,
        rows,
        load: execute,
        search,
        refresh,
        handleTableChange,
        handlePageChange,
    }
}
