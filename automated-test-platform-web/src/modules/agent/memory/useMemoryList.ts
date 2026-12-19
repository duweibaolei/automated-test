/**
 * 记忆列表页状态
 *
 * 职责：筛选条件、分页查询与详情弹窗
 *
 * @Author ByDWL
 */
import type {AgentMemory, MemoryFilterState} from './types'

export function useMemoryList() {
    const filters = reactive<MemoryFilterState>({
        sourceType: undefined,
        memoryType: undefined,
        keyword: '',
    })
    const {sourceType, memoryType, keyword} = toRefs(filters)

    const detailVisible = ref(false)
    const detailMemory = ref<AgentMemory>()

    const {
        rows: memories,
        loading,
        total,
        pageNum,
        pageSize,
        pagination,
        load,
        search: searchPaged,
        handleTableChange: changeTable,
    } = usePagedListQuery<AgentMemory>({
        // 失败提示由请求层统一弹出，列表置空展示空态，不再向调用方抛错
        clearOnError: true,
        request: (pageNum, pageSize) =>
            pageMemories({
                sourceType: sourceType.value,
                memoryType: memoryType.value,
                keyword: keyword.value.trim() || undefined,
                pageNum,
                pageSize,
            }),
    })

    // 筛选并回到第一页
    async function search(): Promise<void> {
        await searchPaged()
    }

    // 重置筛选条件
    async function reset(): Promise<void> {
        sourceType.value = undefined
        memoryType.value = undefined
        keyword.value = ''
        await search()
    }

    // 表格翻页
    function handleTableChange(pager: TablePaginationConfig): void {
        void changeTable(pager)
    }

    // 打开记忆详情
    function openDetail(memory: AgentMemory): void {
        detailMemory.value = memory
        detailVisible.value = true
    }

    onMounted(() => {
        void load()
    })

    return {
        memories,
        loading,
        filters,
        sourceType,
        memoryType,
        keyword,
        detailVisible,
        detailMemory,
        total,
        pageNum,
        pageSize,
        pagination,
        search,
        reset,
        handleTableChange,
        openDetail,
    }
}
