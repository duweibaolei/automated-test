/**
 * Agent 会话历史筛选与角色展示配置
 *
 * @Author ByDWL
 */
import type {TableColumnsType} from 'ant-design-vue'
import type {ConversationFilterState, ConversationSession, ToolCallRecord} from './types'

// 会话历史只有会话 ID 关键词搜索，放在卡片右上角的紧凑筛选栏中
export const CONVERSATION_FILTER_FIELDS: FieldSchema<ConversationFilterState>[] = [
    {
        name: 'keyword',
        type: 'search',
        placeholder: '搜索会话 ID',
        props: {allowClear: true, style: {width: '220px'}},
    },
]

// 会话列表列
export const SESSION_COLUMNS: TableColumnsType<ConversationSession> = [
    {title: '会话 ID', dataIndex: 'sessionId', key: 'sessionId', width: 200},
    {title: '运行次数', dataIndex: 'runCount', key: 'runCount', width: 90},
    {title: '消息数', dataIndex: 'messageCount', key: 'messageCount', width: 80},
    {title: '最近活跃', dataIndex: 'lastActiveAt', key: 'lastActiveAt', width: 160},
]

// 工具调用列
export const TOOL_CALL_COLUMNS: TableColumnsType<ToolCallRecord> = [
    {title: 'Agent', dataIndex: 'agentType', key: 'agentType', width: 130},
    {title: '工具', dataIndex: 'toolName', key: 'toolName', width: 140},
    {title: '状态', dataIndex: 'status', key: 'status', width: 100},
    {title: '耗时', dataIndex: 'latencyMs', key: 'latencyMs', width: 90},
    {title: '错误信息', dataIndex: 'errorMessage', key: 'errorMessage'},
]

// 工具调用状态颜色（原文展示，仅取颜色）
export function toolCallColor(status: string): string {
    return TOOL_CALL_STATUS_META[status as keyof typeof TOOL_CALL_STATUS_META]?.color ?? 'red'
}

// 会话角色展示映射
const ROLE_LABELS: Record<string, string> = {
    user: '用户',
    agent: 'Agent',
    master: '调度汇总',
    system: '系统',
}

// 会话角色标签颜色
const ROLE_COLORS: Record<string, string> = {
    user: 'blue',
    agent: 'green',
    master: 'purple',
    system: 'gray',
}

// 角色名称
export function roleLabel(role?: string): string {
    if (!role) {
        return '-'
    }
    return ROLE_LABELS[role] ?? role
}

// 角色标签颜色
export function roleColor(role?: string): string {
    if (!role) {
        return 'gray'
    }
    return ROLE_COLORS[role] ?? 'gray'
}
