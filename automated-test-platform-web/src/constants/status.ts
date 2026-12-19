/**
 * 领域状态值常量
 * 统一收敛业务逻辑比较中直接书写的状态字符串，与 types 中的联合类型取值保持一致
 *
 * @Author ByDWL
 */

// 启停状态
export const ENABLE_STATUS = {
    ENABLED: 1,
    DISABLED: 0,
} as const

// 任务状态
export const TASK_STATUS = {
    PENDING: 'pending',
    RUNNING: 'running',
    PAUSED: 'paused',
    COMPLETED: 'completed',
    FAILED: 'failed',
    CANCELLED: 'cancelled',
} as const

// 执行记录状态
export const EXECUTION_STATUS = {
    PENDING: 'pending',
    RUNNING: 'running',
    PASSED: 'passed',
    FAILED: 'failed',
    SKIPPED: 'skipped',
    ERROR: 'error',
} as const

// 执行节点状态
export const NODE_STATUS = {
    HEALTHY: 'healthy',
    BUSY: 'busy',
    OFFLINE: 'offline',
    DISABLED: 'disabled',
} as const

// 报告状态
export const REPORT_STATUS = {
    DRAFT: 'draft',
    PUBLISHED: 'published',
} as const

// 缺陷状态
export const DEFECT_STATUS = {
    OPEN: 'open',
    REOPENED: 'reopened',
    RESOLVED: 'resolved',
    CLOSED: 'closed',
} as const

// 变更分析状态
export const ANALYSIS_STATUS = {
    PENDING: 'pending',
    RUNNING: 'running',
    COMPLETED: 'completed',
    FAILED: 'failed',
} as const

// AI 分析摘要状态
export const AI_SUMMARY_STATUS = {
    PENDING: 'pending',
    GENERATING: 'generating',
    GENERATED: 'generated',
    UNAVAILABLE: 'unavailable',
} as const

// AI 分析摘要来源
export const AI_SUMMARY_SOURCE = {
    LLM: 'llm',
    HEURISTIC: 'heuristic',
} as const

// 影响范围来源
export const SELECTION_SOURCE = {
    AUTO: 'auto',
    MANUAL: 'manual',
} as const

// 影响类型
export const IMPACT_KIND = {
    CHANGED_FILE: 'changed_file',
    DIRECT_DEPENDENT: 'direct_dependent',
    TRANSITIVE_DEPENDENT: 'transitive_dependent',
    SYMBOL: 'symbol',
    CHANGED_SYMBOL: 'changed_symbol',
    MANUAL_ADDED: 'manual_added',
    UNKNOWN: 'unknown',
} as const

// 影响关系图节点类型
export const IMPACT_GRAPH_NODE_TYPE = {
    FILE: 'file',
} as const

// 工具调用状态
export const TOOL_CALL_STATUS = {
    SUCCESS: 'success',
    ERROR: 'error',
} as const

// 定位策略
export const LOCATOR_STRATEGY = {
    PRIMARY: 'primary',
    BACKUP: 'backup',
} as const

// 用例健康度展示级别
export const HEALTH_LEVEL = {
    SUCCESS: 'success',
    NORMAL: 'normal',
    EXCEPTION: 'exception',
} as const

// 单步调试会话状态
export const DEBUG_SESSION_STATUS = {
    CREATED: 'CREATED',
    RUNNING: 'RUNNING',
    PAUSED: 'PAUSED',
    COMPLETED: 'COMPLETED',
    STOPPED: 'STOPPED',
    FAILED: 'FAILED',
    EXPIRED: 'EXPIRED',
} as const

// 断言结果数字位
export const ASSERT_RESULT = {
    FAIL: 0,
    PASS: 1,
} as const

// 审计结果
export const AUDIT_RESULT = {
    SUCCESS: 'SUCCESS',
    FAILURE: 'FAILURE',
} as const

// 任务、分析与报告共用的触发来源编码
export const TRIGGER_SOURCE = {
    AUTO: 'auto',
    MANUAL: 'manual',
    SCHEDULED: 'scheduled',
} as const
