/**
 * 侧边栏菜单配置
 *
 * @Author ByDWL
 */
import {ROUTE_PATHS} from '@/constants/route'
import {PERM_AUDIT_LOG} from '@/constants/permission'

export interface MenuItem {
    key: string
    label: string
    icon: Component
    // 访问该菜单所需的权限码，未配置表示不限制
    permission?: string
}

export interface MenuGroup {
    key: string
    label: string
    items: MenuItem[]
}

export const MENU_GROUPS: MenuGroup[] = [
    {
        key: 'overview',
        label: '概览',
        items: [{key: ROUTE_PATHS.DASHBOARD, label: '工作台', icon: DashboardOutlined}],
    },
    {
        key: 'business',
        label: '业务模块',
        items: [
            {key: ROUTE_PATHS.ANALYSIS, label: '变更分析', icon: FileSearchOutlined},
            {key: ROUTE_PATHS.TESTCASES, label: '用例管理', icon: ExperimentOutlined},
            {key: ROUTE_PATHS.TASKS, label: '任务中心', icon: ThunderboltOutlined},
            {key: ROUTE_PATHS.REPORTS, label: '质量报告', icon: FileTextOutlined},
        ],
    },
    {
        key: 'agent',
        label: 'Agent',
        items: [
            {
                key: ROUTE_PATHS.AGENT_CONVERSATIONS,
                label: 'Agent 会话',
                icon: CommentOutlined,
                permission: PERM_CONVERSATION,
            },
            {
                key: ROUTE_PATHS.AGENT_MEMORIES,
                label: 'Agent 记忆',
                icon: BulbOutlined,
                permission: PERM_MEMORY,
            },
        ],
    },
    {
        key: 'system',
        label: '系统',
        items: [
            {key: ROUTE_PATHS.SYSTEM, label: '系统设置', icon: SettingOutlined},
            {
                key: ROUTE_PATHS.AUDIT_LOGS,
                label: '审计日志',
                icon: AuditOutlined,
                permission: PERM_AUDIT_LOG,
            },
        ],
    },
]
