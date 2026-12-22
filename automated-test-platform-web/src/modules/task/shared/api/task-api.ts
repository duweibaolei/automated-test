/**
 * 测试任务查询、维护、状态流转与重跑接口。
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'
import {NUMERIC_FLAG_FALSE} from '@/constants/backend'
import {DEFAULT_BROWSER_TYPE, DEFAULT_TASK_CONCURRENCY, DEFAULT_TASK_RETRY_COUNT} from '@/constants/task'
import {TASK_STATUS, TRIGGER_SOURCE} from '@/constants/status'
import type {Id, PageQuery, PageResult} from '@/types/common'
import type {BackendTask, BackendTaskDetail} from '../backend-types'
import type {TaskDetail, TaskFormState, TaskOverview, TestTask} from '../types'

/** 任务查询参数 */
export interface TaskQuery extends PageQuery {
    keyword?: string
    status?: string
    triggerSource?: string
}

/** 任务更新参数（仅提交需要修改的字段） */
export interface TaskUpdatePayload {
    taskName?: string
    envId?: Id | '' | null
    browserType?: TestTask['browserType']
    concurrency?: number
    retryCount?: number
    scheduleCron?: string
    caseIds?: Id[]
}

/** 分页查询任务 */
export async function pageTasks(query: TaskQuery): Promise<PageResult<TestTask>> {
    const result = await actionRequest<PageResult<BackendTask>>('testTask.pageTasks', query)
    return {
        ...result,
        data: result.data.map(toTestTask),
    }
}

/** 查询任务详情（含关联用例 ID） */
export async function getTaskDetail(id: Id): Promise<TaskDetail> {
    const task = await actionRequest<BackendTaskDetail>('testTask.getTask', {id})
    return {
        ...toTestTask(task),
        caseIds: (task.cases ?? []).map((item) => item.caseId),
    }
}

/** 创建任务（创建后为 pending，不自动触发） */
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

/** 取消任务 */
export function cancelTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.transition', {id, operation: 'cancel'})
}

/** 暂停任务 */
export function pauseTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.transition', {id, operation: 'pause'})
}

/** 恢复任务 */
export function resumeTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.transition', {id, operation: 'resume'})
}

/** 更新任务（部分字段） */
export function updateTestTask(id: Id, payload: TaskUpdatePayload): Promise<void> {
    const request = {...payload, envId: normalizeOptionalId(payload.envId), id}
    return actionRequest<void>('testTask.updateTask', request)
}

/** 删除任务（逻辑删除） */
export function deleteTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.deleteTask', {id})
}

/** 启用任务 */
export function enableTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.toggleEnabled', {id, operation: 'enable'})
}

/** 停用任务 */
export function disableTestTask(id: Id): Promise<void> {
    return actionRequest<void>('testTask.toggleEnabled', {id, operation: 'disable'})
}

/** 触发任务（仅 pending 可触发） */
export function triggerTask(id: Id): Promise<void> {
    return actionRequest<void>('taskExecution.trigger', {id})
}

/** 重新执行任务（仅 completed/failed，在原任务上递增执行次数并重新执行全部用例） */
export function rerunTestTask(id: Id): Promise<Id> {
    return actionRequest<Id>('testTask.rerun', {id, operation: 'rerun'})
}

/** 重跑失败用例（可选指定执行记录，只重跑该记录对应用例） */
export function rerunFailedCases(id: Id, executionId?: Id): Promise<Id> {
    return actionRequest<Id>('testTask.rerun', {id, operation: 'rerun_failed', executionId})
}

/** 查询任务全局概览（全库按状态统计） */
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

/** 可选 ID 的空字符串与 null 统一视为未传，避免后端 Long 参数转换失败 */
function normalizeOptionalId(value: Id | '' | null | undefined): Id | undefined {
    return value || undefined
}

/** 后端任务 → 页面任务 */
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
