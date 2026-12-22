/**
 * Agent 业务模块清单
 *
 * @Author ByDWL
 */
import {BulbOutlined, CommentOutlined} from '@ant-design/icons-vue'
import {MENU_GROUP_KEYS} from '@/constants/menu'
import {PERM_CONVERSATION, PERM_MEMORY} from '@/constants/permission'
import {ROUTE_NAMES, ROUTE_PATHS} from '@/constants/route'
import type {BusinessModuleDefinition} from '@/types/module'

// Agent 模块：会话历史与长期记忆
export const agentModule: BusinessModuleDefinition = {
    key: 'agent',
    title: 'Agent',
    routes: [
        {
            path: ROUTE_PATHS.AGENT_CONVERSATIONS,
            name: ROUTE_NAMES.AGENT_CONVERSATIONS,
            component: () => import('./conversation/ConversationHistoryView.vue'),
            meta: {title: 'Agent 会话历史', requiresAuth: true, permission: PERM_CONVERSATION},
            menu: {group: MENU_GROUP_KEYS.AGENT, label: 'Agent 会话', icon: CommentOutlined},
        },
        {
            path: ROUTE_PATHS.AGENT_MEMORIES,
            name: ROUTE_NAMES.AGENT_MEMORIES,
            component: () => import('./memory/MemoryListView.vue'),
            meta: {title: 'Agent 记忆', requiresAuth: true, permission: PERM_MEMORY},
            menu: {group: MENU_GROUP_KEYS.AGENT, label: 'Agent 记忆', icon: BulbOutlined},
        },
    ],
}
