/**
 * 领域状态值枚举
 * 统一收敛业务逻辑比较中直接书写的状态字符串，与后端枚举字段取值严格一致
 *
 * 字符串枚举同时作为值和类型使用：`TASK_STATUS.PENDING` 取值，`TASK_STATUS` 作类型
 *
 * @Author ByDWL
 */

// 启停状态（数值型枚举，与数据库字段值对齐）
export enum ENABLE_STATUS {
    ENABLED = 1,
    DISABLED = 0,
}

// 任务状态
export enum TASK_STATUS {
    PENDING = 'pending',
    RUNNING = 'running',
    PAUSED = 'paused',
    COMPLETED = 'completed',
    FAILED = 'failed',
    CANCELLED = 'cancelled',
}

// 执行记录状态
export enum EXECUTION_STATUS {
    PENDING = 'pending',
    RUNNING = 'running',
    PASSED = 'passed',
    FAILED = 'failed',
    SKIPPED = 'skipped',
    ERROR = 'error',
}

// 执行节点状态
export enum NODE_STATUS {
    HEALTHY = 'healthy',
    BUSY = 'busy',
    OFFLINE = 'offline',
    DISABLED = 'disabled',
}

// 报告状态
export enum REPORT_STATUS {
    DRAFT = 'draft',
    PUBLISHED = 'published',
}

// 报告链路节点状态
export enum LINK_NODE_STATUS {
    PASSED = 'passed',
    WARNING = 'warning',
    FAILED = 'failed',
}

// 缺陷状态
export enum DEFECT_STATUS {
    OPEN = 'open',
    REOPENED = 'reopened',
    RESOLVED = 'resolved',
    CLOSED = 'closed',
}

// 变更分析状态
export enum ANALYSIS_STATUS {
    PENDING = 'pending',
    RUNNING = 'running',
    COMPLETED = 'completed',
    FAILED = 'failed',
}

// 风险等级
export enum RISK_LEVEL {
    HIGH = 'high',
    MEDIUM = 'medium',
    LOW = 'low',
}

// 处理状态
export enum HANDLING_STATUS {
    PENDING = 'pending',
    TESTED = 'tested',
    BYPASSED = 'bypassed',
}

// 影响类型
export enum AFFECTED_TYPE {
    ADDED = 'added',
    MODIFIED = 'modified',
    DELETED = 'deleted',
    RISK_AFFECTED = 'risk_affected',
}

// AI 分析摘要状态
export enum AI_SUMMARY_STATUS {
    PENDING = 'pending',
    GENERATING = 'generating',
    GENERATED = 'generated',
    UNAVAILABLE = 'unavailable',
}

// AI 分析摘要来源
export enum AI_SUMMARY_SOURCE {
    LLM = 'llm',
    HEURISTIC = 'heuristic',
}

// 影响范围来源
export enum SELECTION_SOURCE {
    AUTO = 'auto',
    MANUAL = 'manual',
}

// 影响类型
export enum IMPACT_KIND {
    CHANGED_FILE = 'changed_file',
    DIRECT_DEPENDENT = 'direct_dependent',
    TRANSITIVE_DEPENDENT = 'transitive_dependent',
    SYMBOL = 'symbol',
    CHANGED_SYMBOL = 'changed_symbol',
    MANUAL_ADDED = 'manual_added',
    UNKNOWN = 'unknown',
}

// 影响关系图节点类型
export enum IMPACT_GRAPH_NODE_TYPE {
    FILE = 'file',
}

// 工具调用状态
export enum TOOL_CALL_STATUS {
    SUCCESS = 'success',
    ERROR = 'error',
}

// 测试用例状态
export enum CASE_STATUS {
    ACTIVE = 'active',
    UNSTABLE = 'unstable',
    DISABLED = 'disabled',
    DRAFT = 'draft',
}

// 覆盖范围类型
export enum SCOPE_TYPE {
    FRONTEND_PAGE = 'frontend_page',
    FRONTEND_COMPONENT = 'frontend_component',
    BACKEND_API = 'backend_api',
    BACKEND_SERVICE = 'backend_service',
    DATABASE_TABLE = 'database_table',
}

// 定位策略
export enum LOCATOR_STRATEGY {
    PRIMARY = 'primary',
    BACKUP = 'backup',
}

// 用例健康度展示级别
export enum HEALTH_LEVEL {
    SUCCESS = 'success',
    NORMAL = 'normal',
    EXCEPTION = 'exception',
}

// 单步调试会话状态
export enum DEBUG_SESSION_STATUS {
    CREATED = 'CREATED',
    RUNNING = 'RUNNING',
    PAUSED = 'PAUSED',
    COMPLETED = 'COMPLETED',
    STOPPED = 'STOPPED',
    FAILED = 'FAILED',
    EXPIRED = 'EXPIRED',
}

// 断言结果（数值型枚举，0=失败 1=通过，与数据库字段对齐）
export enum ASSERT_RESULT {
    FAIL = 0,
    PASS = 1,
}

// 步骤结果筛选值
export enum LOG_FILTER {
    PASS = 'pass',
    FAIL = 'fail',
}

// 执行日志级别
export enum TASK_LOG_LEVEL {
    INFO = 'info',
    PASS = 'pass',
    WARN = 'warn',
    ERROR = 'error',
}

// 审计结果
export enum AUDIT_RESULT {
    SUCCESS = 'SUCCESS',
    FAILURE = 'FAILURE',
}

// 任务、分析与报告共用的触发来源编码
export enum TRIGGER_SOURCE {
    AUTO = 'auto',
    MANUAL = 'manual',
    SCHEDULED = 'scheduled',
}
