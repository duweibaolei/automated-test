/**
 * 任务执行记录、步骤结果与增量日志接口。
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'
import {NUMERIC_FLAG_FALSE, NUMERIC_FLAG_TRUE} from '@/constants/backend'
import {INITIAL_LOG_SEQ} from '@/constants/common'
import {EXECUTION_LOG_LIMIT} from '@/constants/pagination'
import {ASSERT_RESULT, EXECUTION_STATUS, LOCATOR_STRATEGY} from '@/constants/status'
import type {Id} from '@/types/common'
import type {BackendExecutionStep, BackendTaskExecution} from '../backend-types'
import type {ExecutionLogsResult, ExecutionStepResult, TaskExecution} from '../types'

/** 查询任务的执行记录 */
export async function listTaskExecutions(taskId: Id): Promise<TaskExecution[]> {
    const rows = await actionRequest<BackendTaskExecution[]>('taskExecution.query', {
        target: 'executions',
        id: taskId,
    })
    return rows.map(toTaskExecution)
}

/** 查询执行记录的步骤结果 */
export async function listExecutionSteps(executionId: Id): Promise<ExecutionStepResult[]> {
    const rows = await actionRequest<BackendExecutionStep[]>('taskExecution.query', {
        target: 'steps',
        id: executionId,
    })
    return rows.map(toExecutionStep)
}

/** 查询执行过程日志（按 seq 增量拉取，finished 为 true 时停止轮询） */
export function listExecutionLogs(executionId: Id, afterSeq: number = INITIAL_LOG_SEQ): Promise<ExecutionLogsResult> {
    return actionRequest<ExecutionLogsResult>('taskExecution.query', {
        target: 'logs',
        id: executionId,
        afterSeq,
        limit: EXECUTION_LOG_LIMIT,
    })
}

/** 后端执行记录 → 页面执行记录 */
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

/** 后端步骤结果 → 页面步骤结果 */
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
