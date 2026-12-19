/**
 * 会话历史页状态
 *
 * 职责：会话分页、选中会话的消息加载与运行级工具调用弹窗
 *
 * @Author ByDWL
 */
import type {ConversationMessage, ConversationSession, ToolCallRecord} from './types'

export function useConversationHistory() {
    const keyword = ref('')
    const selectedSessionId = ref<string>()
    const messages = ref<ConversationMessage[]>([])
    const messagesLoading = ref(false)

    const toolCallVisible = ref(false)
    const toolCallRunId = ref<string>()
    const toolCalls = ref<ToolCallRecord[]>([])
    const toolCallsLoading = ref(false)

    const {
        rows: sessions,
        loading,
        total,
        pageNum,
        pageSize,
        pagination,
        load,
        search: searchPaged,
        handleTableChange: changeTable,
    } = usePagedListQuery<ConversationSession>({
        // 失败提示由请求层统一弹出，列表置空展示空态，不再向调用方抛错
        clearOnError: true,
        request: (pageNum, pageSize) =>
            pageConversations({
                keyword: keyword.value.trim() || undefined,
                pageNum,
                pageSize,
            }),
    })

    // 关键字搜索并回到第一页
    async function search(): Promise<void> {
        await searchPaged()
    }

    // 表格翻页
    function handleTableChange(pager: TablePaginationConfig): void {
        void changeTable(pager)
    }

    // 选中会话并加载消息；先清空旧数据避免请求失败时残留上一会话内容
    async function selectSession(session: ConversationSession): Promise<void> {
        selectedSessionId.value = session.sessionId
        messages.value = []
        messagesLoading.value = true
        try {
            messages.value = await listSessionMessages(session.sessionId)
        } catch {
            // 失败提示由请求层统一弹出，页面保持空态
            messages.value = []
        } finally {
            messagesLoading.value = false
        }
    }

    // 打开某次运行的工具调用弹窗；先清空旧数据避免请求失败时残留上一次内容
    async function openToolCalls(runId?: string): Promise<void> {
        if (!runId) {
            return
        }
        toolCallRunId.value = runId
        toolCallVisible.value = true
        toolCalls.value = []
        toolCallsLoading.value = true
        try {
            toolCalls.value = await listRunToolCalls(runId)
        } catch {
            // 失败提示由请求层统一弹出，弹窗保持空态
            toolCalls.value = []
        } finally {
            toolCallsLoading.value = false
        }
    }

    onMounted(() => {
        void load()
    })

    return {
        sessions,
        loading,
        keyword,
        selectedSessionId,
        messages,
        messagesLoading,
        toolCallVisible,
        toolCallRunId,
        toolCalls,
        toolCallsLoading,
        total,
        pageNum,
        pageSize,
        pagination,
        search,
        handleTableChange,
        selectSession,
        openToolCalls,
    }
}
