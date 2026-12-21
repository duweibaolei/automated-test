/**
 * 路由名称、路径与查询参数枚举
 * 与 router/index.ts 中的路由定义保持一致，避免跳转、菜单和页面各自维护字符串
 *
 * @Author ByDWL
 */

// 路由名称枚举
export enum ROUTE_NAMES {
    LOGIN = 'login',
    DASHBOARD = 'dashboard',
    ANALYSIS = 'analysis',
    TESTCASES = 'testcases',
    TASKS = 'tasks',
    REPORTS = 'reports',
    AGENT_CONVERSATIONS = 'agent-conversations',
    AGENT_MEMORIES = 'agent-memories',
    SYSTEM = 'system',
    AUDIT_LOGS = 'audit-logs',
    NOT_FOUND = 'not-found',
}

// 路由绝对路径枚举
export enum ROUTE_PATHS {
    ROOT = '/',
    LOGIN = '/login',
    DASHBOARD = '/dashboard',
    ANALYSIS = '/analysis',
    TESTCASES = '/testcases',
    TASKS = '/tasks',
    REPORTS = '/reports',
    AGENT_CONVERSATIONS = '/agent/conversations',
    AGENT_MEMORIES = '/agent/memories',
    SYSTEM = '/system',
    AUDIT_LOGS = '/audit-logs',
}

// 路由查询参数键枚举
export enum ROUTE_QUERY_KEYS {
    REDIRECT = 'redirect',
    TASK_ID = 'taskId',
    REPORT_ID = 'reportId',
}
