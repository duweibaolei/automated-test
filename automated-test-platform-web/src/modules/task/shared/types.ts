/**
 * 任务中心类型，字段来源：04_Implement_control_measures.sql + 任务中心原型
 *
 * @Author ByDWL
 */
import type {Id} from '@/types/common'
import type {CaseSource} from '@/modules/testcase/shared/types'

// 触发来源
export type TaskTriggerSource = 'auto' | 'manual' | 'scheduled'

// 任务状态
export type TaskStatus = 'pending' | 'running' | 'paused' | 'completed' | 'failed' | 'cancelled'

// 执行状态
export type ExecutionStatus = 'pending' | 'running' | 'passed' | 'failed' | 'skipped' | 'error'

// 执行节点状态
export type ExecNodeStatus = 'healthy' | 'offline' | 'busy' | 'disabled'

// 执行节点筛选
export type ExecNodeFilter = 'all' | 'online' | 'offline' | 'busy' | 'disabled'

// 浏览器类型
export type BrowserType = 'chromium' | 'firefox' | 'webkit' | 'edge' | 'api' | 'android' | 'ios'

// 测试任务，对应 test_task 表
export interface TestTask {
    id: Id
    taskNo: string
    taskName: string
    triggerSource: TaskTriggerSource
    triggerUserId?: Id
    triggerUserName?: string
    analysisId?: Id
    envId?: Id
    envName?: string
    browserType: BrowserType
    concurrency: number
    retryTimes: number
    cronExpression?: string
    nextFireTime?: string
    enabled?: boolean
    status: TaskStatus
    progress: number
    passedCount: number
    failedCount: number
    skippedCount: number
    totalCount: number
    startTime?: string
    endTime?: string
    durationMs?: number
    createdAt?: string
}

// 任务详情（含关联用例 ID）
export type TaskDetail = TestTask & { caseIds: Id[] }

// 执行节点，对应 exec_node 表
export interface ExecNode {
    id: Id
    nodeName: string
    nodeHost: string
    nodePort: number
    browsers: BrowserType[]
    maxConcurrency: number
    status: ExecNodeStatus
    lastHeartbeat?: string
    runningCount?: number
    // 在执行的任务数（来自概览接口运行态）
    inFlight?: number
}

// 任务执行记录，对应 task_execution 表
export interface TaskExecution {
    id: Id
    taskId: Id
    taskName?: string
    caseId: Id
    caseNo?: string
    caseName?: string
    nodeId?: Id
    nodeName?: string
    retryIndex: number
    status: ExecutionStatus
    startTime?: string
    endTime?: string
    durationMs?: number
    failedStepOrder?: number
    errorMessage?: string
    screenshotUrl?: string
    videoUrl?: string
}

// 执行步骤结果，对应 execution_step_result 表
export interface ExecutionStepResult {
    id: Id
    executionId: Id
    stepOrder: number
    actionType: string
    assertType?: string
    assertResult?: 0 | 1 | null
    actualValue?: string
    durationMs?: number
    errorMessage?: string
    locatorStrategy?: 'primary' | 'backup'
}

// 执行过程日志，来自 Redis 实时日志接口（按 seq 增量轮询）
export interface ExecutionLog {
    executionId: Id
    seq: number
    time: string
    level: string
    message: string
    stepOrder?: number
    caseNo?: string
}

// 执行日志查询结果，finished 为 true 时前端应停止轮询
export interface ExecutionLogsResult {
    logs: ExecutionLog[]
    finished: boolean
}

// 任务统计概览
export interface TaskOverview {
    running: number
    pending: number
    completedToday: number
    failedToday: number
}

// 任务列表展示项（补充代码分支等聚合展示字段）
export interface TaskListItem extends TestTask {
    branchName?: string
    browserLabel: string
}

// 执行节点运行负载
export interface ExecNodeLoad {
    id: Id
    nodeName: string
    status: ExecNodeStatus
    inFlight: number
    maxConcurrent: number
    loadPercent: number
}

// 执行节点统计概览
export interface ExecNodeOverview {
    total: number
    healthy: number
    disabled: number
    offline: number
    totalConcurrency: number
    runningExecutions: number
    queuedExecutions: number
    minInstances: number
    maxInstances: number
    nodes: ExecNodeLoad[]
}

// 执行节点弹性伸缩配置
export interface ExecScalingConfig {
    minInstances: number
    maxInstances: number
    updatedAt?: string
}

// 实时日志级别
export type TaskLogLevel = 'info' | 'pass' | 'warn' | 'error'

// 实时日志条目
export interface TaskLogEntry {
    time: string
    level: TaskLogLevel
    content: string
}

// 执行步骤结果汇总
export interface StepResultSummary {
    totalSteps: number
    passedSteps: number
    failedSteps: number
    durationText: string
}

// 用例选择项（创建任务用）
export interface TaskCaseOption {
    id: Id
    caseNo: string
    caseName: string
    source: CaseSource
}

// 创建任务表单（前端演示类型）
export interface TaskFormState {
    taskName: string
    caseScope: 'case_set' | 'module' | 'link'
    caseIds: Id[]
    envId?: Id
    browserType: BrowserType
    concurrency: number
    retryTimes: number
    scheduled: boolean
    cronExpression?: string
}

// 新增执行节点表单
export interface ExecNodeFormState {
    nodeName: string
    nodeHost: string
    nodePort: number
    browsers: BrowserType[]
    maxConcurrency: number
    heartbeatInterval: number
    description: string
}
