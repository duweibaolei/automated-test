/**
 * 任务中心接口
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'
import {NUMERIC_FLAG_FALSE, NUMERIC_FLAG_TRUE} from '@/constants/backend'
import {
    DEFAULT_BROWSER_TYPE,
    DEFAULT_NODE_MAX_CONCURRENCY,
    DEFAULT_TASK_CONCURRENCY,
    DEFAULT_TASK_RETRY_COUNT,
} from '@/constants/task'
import {
    ASSERT_RESULT,
    EXECUTION_STATUS,
    LOCATOR_STRATEGY,
    NODE_STATUS,
    TASK_STATUS,
    TRIGGER_SOURCE,
} from '@/constants/status'

// 任务查询参数
export interface TaskQuery extends PageQuery {
    keyword?: string
    status?: string
    triggerSource?: string
}

// 任务更新参数（仅提交需要修改的字段）
export interface TaskUpdatePayload {
    taskName?: string
    envId?: Id | '' | null
    browserType?: BrowserType
    concurrency?: number
    retryCount?: number
    scheduleCron?: string
    caseIds?: Id[]
}

// 分页查询任务
export async function pageTasks(query: TaskQuery): Promise<PageResult<TestTask>> {
    const result = await actionRequest<PageResult<BackendTask>>('testTask.pageTasks', query)
    return {
        ...result,
        data: result.data.map(toTestTask),
    }
}

// 查询任务详情（含关联用例 ID）
export async function getTaskDetail(id: Id): Promise<TaskDetail> {
    const task = await actionRequest<BackendTaskDetail>('testTask.getTask', {id})
    return {
        ...toTestTask(task),
        caseIds: (task.cases ?? []).map((item) => item.caseId),
    }
}

// 创建任务（创建后为 pending，不自动触发）
export async function createTask(payload: TaskFormState): Promise<Id> {
    return actionRequest<Id>('testTask.createTask', {
        taskName: payload.taskName,
        triggerSource: payload.scheduled ? TRIGGER_SOURCE.SCHEDULED : TRIGGER_SOURCE.MANUAL,
        envId: normalizeOptionalId(payload.envId),
        browserType: payload.browserType,
        concurrency: payload.concurrency,
        retryCount: payload.retryTimes,
        scheduleCron: payload.cronExpression,
        caseIds: payload.caseIds,
    })
}

// 取消任务
export function cancelTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.transition', {id, operation: 'cancel'})
}

// 暂停任务
export function pauseTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.transition', {id, operation: 'pause'})
}

// 恢复任务
export function resumeTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.transition', {id, operation: 'resume'})
}

// 更新任务（部分字段）
export function updateTestTask(id: Id, payload: TaskUpdatePayload): Promise<void> {
    const request = {...payload, envId: normalizeOptionalId(payload.envId), id}
    return actionRequest<void>('testTask.updateTask', request)
}

// 删除任务（逻辑删除）
export function deleteTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.deleteTask', {id})
}

// 启用任务
export function enableTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.toggleEnabled', {id, operation: 'enable'})
}

// 停用任务
export function disableTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.toggleEnabled', {id, operation: 'disable'})
}

// 触发任务（仅 pending 可触发）
export function triggerTask(id: Id): Promise<void> {
    return actionRequest<void>('taskExecution.trigger', {id})
}

// 重新执行任务（仅 completed/failed，在原任务上递增执行次数并重新执行全部用例）
export function rerunTestTask(id: Id): Promise<Id> {
    return actionRequest<Id>('testTask.rerun', {id, operation: 'rerun'})
}

// 重跑失败用例（可选指定执行记录，只重跑该记录对应用例）
export function rerunFailedCases(id: Id, executionId?: Id): Promise<Id> {
    return actionRequest<Id>('testTask.rerun', {id, operation: 'rerun_failed', executionId})
}

// 查询任务的执行记录
export async function listTaskExecutions(taskId: Id): Promise<TaskExecution[]> {
    const rows = await actionRequest<BackendTaskExecution[]>('taskExecution.query', {
        target: 'executions',
        id: taskId,
    })
    return rows.map(toTaskExecution)
}

// 查询执行记录的步骤结果
export async function listExecutionSteps(executionId: Id): Promise<ExecutionStepResult[]> {
    const rows = await actionRequest<BackendExecutionStep[]>('taskExecution.query', {
        target: 'steps',
        id: executionId,
    })
    return rows.map(toExecutionStep)
}

// 查询执行过程日志（按 seq 增量拉取，finished 为 true 时停止轮询）
export function listExecutionLogs(executionId: Id, afterSeq: number = INITIAL_LOG_SEQ): Promise<ExecutionLogsResult> {
    return actionRequest<ExecutionLogsResult>('taskExecution.query', {
        target: 'logs',
        id: executionId,
        afterSeq,
        limit: EXECUTION_LOG_LIMIT,
    })
}

// 查询执行节点（后端分页，页面一次取全量）
export async function listExecNodes(): Promise<ExecNode[]> {
    const result = await actionRequest<PageResult<BackendExecNode>>('execNode.pageNodes', {
        pageNum: FIRST_PAGE_NUM,
        pageSize: FETCH_ALL_PAGE_SIZE,
    })
    return result.data.map(toExecNode)
}

// 注册执行节点
export function registerExecNode(payload: {
    nodeName: string
    nodeHost: string
    nodePort: number
    browsers: BrowserType[]
    maxConcurrency: number
}): Promise<Id> {
    return actionRequest<Id>('execNode.registerNode', {
        nodeName: payload.nodeName,
        nodeHost: payload.nodeHost,
        nodePort: payload.nodePort,
        browserTypes: payload.browsers.join(','),
        maxConcurrent: payload.maxConcurrency,
    })
}

// 更新执行节点
export function updateExecNode(
    id: Id,
    payload: {
        nodeName: string
        nodeHost: string
        nodePort: number
        browsers: BrowserType[]
        maxConcurrency: number
    },
): Promise<void> {
    return actionRequest<void>('execNode.updateNode', {
        id,
        nodeName: payload.nodeName,
        nodeHost: payload.nodeHost,
        nodePort: payload.nodePort,
        browserTypes: payload.browsers.join(','),
        maxConcurrent: payload.maxConcurrency,
    })
}

// 删除执行节点
export function deleteExecNode(id: Id): Promise<void> {
    return actionRequest<void>('execNode.deleteNode', {id})
}

// 上报节点心跳
export function heartbeatExecNode(id: Id): Promise<void> {
    return actionRequest<void>('execNode.heartbeat', {id})
}

// 启用执行节点
export function enableExecNode(id: Id): Promise<void> {
    return actionRequest<void>('execNode.toggleEnabled', {id, operation: 'enable'})
}

// 停用执行节点
export function disableExecNode(id: Id): Promise<void> {
    return actionRequest<void>('execNode.toggleEnabled', {id, operation: 'disable'})
}

// 查询任务全局概览（全库按状态统计）
export async function getTaskOverview(): Promise<TaskOverview> {
    const data = await actionRequest<{
        running?: number
        pending?: number
        completed?: number
        failed?: number
    }>('testTask.overviewTasks')
    return {
        running: data.running ?? 0,
        pending: data.pending ?? 0,
        completedToday: data.completed ?? 0,
        failedToday: data.failed ?? 0,
    }
}

// 查询执行节点概览（含运行负载与伸缩配置）
export async function getExecNodeOverview(): Promise<ExecNodeOverview> {
    const data = await actionRequest<BackendExecNodeOverview>('execNode.overview')
    return toExecNodeOverview(data)
}

// 查询节点弹性伸缩配置
export async function getScalingConfig(): Promise<ExecScalingConfig> {
    const data = await actionRequest<BackendExecScalingConfig>('execNode.scalingConfig')
    return {
        minInstances: data.minInstances ?? DEFAULT_MIN_INSTANCES,
        maxInstances: data.maxInstances ?? DEFAULT_MAX_INSTANCES,
        updatedAt: data.updatedAt ?? undefined,
    }
}

// 更新节点弹性伸缩配置
export function updateScalingConfig(payload: { minInstances: number; maxInstances: number }): Promise<void> {
    return actionRequest<void>('execNode.updateScalingConfig', payload)
}

// 可选 ID 的空字符串与 null 统一视为未传，避免后端 Long 参数转换失败
function normalizeOptionalId(value: Id | '' | null | undefined): Id | undefined {
    return value || undefined
}

// 后端任务 → 页面任务
function toTestTask(task: BackendTask): TestTask {
    return {
        id: task.id,
        taskNo: task.taskNo,
        taskName: task.taskName,
        triggerSource: (task.triggerSource ?? TRIGGER_SOURCE.MANUAL) as TestTask['triggerSource'],
        triggerUserId: task.triggerUserId ?? undefined,
        analysisId: task.analysisId ?? undefined,
        envId: task.envId ?? undefined,
        browserType: (task.browserType ?? DEFAULT_BROWSER_TYPE) as TestTask['browserType'],
        concurrency: task.concurrency ?? DEFAULT_TASK_CONCURRENCY,
        retryTimes: task.retryCount ?? DEFAULT_TASK_RETRY_COUNT,
        cronExpression: task.scheduleCron ?? undefined,
        nextFireTime: task.nextFireTime ?? undefined,
        enabled: task.enabled !== NUMERIC_FLAG_FALSE,
        status: (task.status ?? TASK_STATUS.PENDING) as TestTask['status'],
        progress: task.progress ?? 0,
        passedCount: task.passCount ?? 0,
        failedCount: task.failCount ?? 0,
        skippedCount: task.skipCount ?? 0,
        totalCount: task.totalCount ?? 0,
        startTime: task.startTime ?? undefined,
        endTime: task.endTime ?? undefined,
        durationMs: task.durationMs ?? undefined,
        createdAt: task.createdAt ?? undefined,
    }
}

// 后端执行记录 → 页面执行记录
function toTaskExecution(row: BackendTaskExecution): TaskExecution {
    return {
        id: row.id,
        taskId: row.taskId,
        caseId: row.caseId,
        caseNo: row.caseNo ?? undefined,
        caseName: row.caseName ?? undefined,
        nodeId: row.nodeId ?? undefined,
        retryIndex: row.retryIndex ?? 0,
        status: (row.status ?? EXECUTION_STATUS.PENDING) as TaskExecution['status'],
        startTime: row.startTime ?? undefined,
        endTime: row.endTime ?? undefined,
        durationMs: row.durationMs ?? undefined,
        failedStepOrder: row.failedStep ?? undefined,
        errorMessage: row.errorMessage ?? undefined,
        screenshotUrl: row.screenshotUrl ?? undefined,
        videoUrl: row.videoUrl ?? undefined,
    }
}

// 后端步骤结果 → 页面步骤结果
function toExecutionStep(row: BackendExecutionStep): ExecutionStepResult {
    return {
        id: row.id,
        executionId: row.executionId,
        stepOrder: row.stepOrder,
        actionType: row.actionType,
        assertType: row.assertType ?? undefined,
        assertResult:
            row.assertPassed === NUMERIC_FLAG_TRUE
                ? ASSERT_RESULT.PASS
                : row.assertPassed === NUMERIC_FLAG_FALSE
                    ? ASSERT_RESULT.FAIL
                    : null,
        actualValue: row.actualValue ?? undefined,
        durationMs: row.durationMs ?? undefined,
        errorMessage: row.errorMessage ?? undefined,
        locatorStrategy:
            row.locatorUsed === LOCATOR_STRATEGY.BACKUP
                ? LOCATOR_STRATEGY.BACKUP
                : row.locatorUsed === LOCATOR_STRATEGY.PRIMARY
                    ? LOCATOR_STRATEGY.PRIMARY
                    : undefined,
    }
}

// 后端节点概览 → 页面概览
function toExecNodeOverview(data: BackendExecNodeOverview): ExecNodeOverview {
    return {
        total: data.total ?? 0,
        healthy: data.healthy ?? 0,
        disabled: data.disabled ?? 0,
        offline: data.offline ?? 0,
        totalConcurrency: data.totalConcurrency ?? 0,
        runningExecutions: data.runningExecutions ?? 0,
        queuedExecutions: data.queuedExecutions ?? 0,
        minInstances: data.minInstances ?? DEFAULT_MIN_INSTANCES,
        maxInstances: data.maxInstances ?? DEFAULT_MAX_INSTANCES,
        nodes: (data.nodes ?? []).map((node) => ({
            id: node.id,
            nodeName: node.nodeName,
            status: (node.status ?? NODE_STATUS.HEALTHY) as ExecNode['status'],
            inFlight: node.inFlight ?? 0,
            maxConcurrent: node.maxConcurrent ?? DEFAULT_NODE_MAX_CONCURRENCY,
            loadPercent: node.loadPercent ?? 0,
        })),
    }
}

// 后端节点 → 页面节点
function toExecNode(node: BackendExecNode): ExecNode {
    return {
        id: node.id,
        nodeName: node.nodeName,
        nodeHost: node.nodeHost,
        nodePort: node.nodePort,
        browsers: (node.browserTypes ? node.browserTypes.split(',') : []) as BrowserType[],
        maxConcurrency: node.maxConcurrent ?? DEFAULT_NODE_MAX_CONCURRENCY,
        status: (node.status ?? NODE_STATUS.HEALTHY) as ExecNode['status'],
        lastHeartbeat: node.lastHeartbeat ?? undefined,
    }
}
