/**
 * Agent 会话历史筛选与角色展示配置
 *
 * @Author ByDWL
 */
import type {ConversationFilterState} from './types'

// 会话历史只有会话 ID 关键词搜索，放在卡片右上角的紧凑筛选栏中
export const CONVERSATION_FILTER_FIELDS: FieldSchema<ConversationFilterState>[] = [
    {
        name: 'keyword',
        type: 'search',
        placeholder: '搜索会话 ID',
        props: {allowClear: true, style: {width: '220px'}},
    },
]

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
