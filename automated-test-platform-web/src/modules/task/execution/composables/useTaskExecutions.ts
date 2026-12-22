/**
 * 任务执行记录与步骤结果弹窗状态
 * 职责：维护步骤弹窗开关、当前任务、执行记录列表、选中记录与步骤明细，
 * 加载/切换执行记录时把同一份日志状态回写给实时日志面板并复用其轮询
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'
import {ASSERT_RESULT} from '@/constants/status'
import type {ExecutionStepResult, StepResultSummary, TaskExecution, TaskListItem} from '../../shared/types'

// 执行记录变化时需要同步的日志面板状态与轮询入口（传 ref 对象引用，保持同一响应式来源）
export interface TaskExecutionsLogDeps {
    logTask: Ref<TaskListItem | null>
    logExecution: Ref<TaskExecution | null>
    logSteps: Ref<ExecutionStepResult[]>
    startLogPolling: (execution: TaskExecution | null) => void
}

export function useTaskExecutions(deps: TaskExecutionsLogDeps) {
    const {logTask, logExecution, logSteps, startLogPolling} = deps

    // 执行步骤弹窗开关与当前任务
    const stepModalOpen = ref(false)
    const stepTask = ref<TaskListItem | null>(null)

    // 执行记录与步骤
    const executions = ref<TaskExecution[]>([])
    const selectedExecutionId = ref<Id>()
    const steps = ref<ExecutionStepResult[]>([])
    const executionsLoading = ref(false)
    const stepsLoading = ref(false)

    const stepSummary = computed<StepResultSummary>(() => {
        const passed = steps.value.filter((step) => step.assertResult === ASSERT_RESULT.PASS).length
        const failed = steps.value.filter((step) => step.assertResult === ASSERT_RESULT.FAIL).length
        const duration = steps.value.reduce((sum, step) => sum + (step.durationMs ?? 0), 0)
        return {
            totalSteps: steps.value.length,
            passedSteps: passed,
            failedSteps: failed,
            durationText: formatDuration(duration),
        }
    })

    // 加载任务执行记录
    async function loadExecutions(taskId: Id): Promise<void> {
        executionsLoading.value = true
        executions.value = []
        selectedExecutionId.value = undefined
        steps.value = []
        try {
            const rows = await listTaskExecutions(taskId)
            executions.value = rows
            if (rows.length > 0) {
                await selectExecution(rows[0])
            } else if (stepModalOpen.value) {
                logTask.value = stepTask.value
                logExecution.value = null
                logSteps.value = []
            }
        } catch {
            executions.value = []
        } finally {
            executionsLoading.value = false
        }
    }

    // 选中执行记录并加载步骤
    async function selectExecution(row: TaskExecution): Promise<void> {
        selectedExecutionId.value = row.id
        stepsLoading.value = true
        steps.value = []
        try {
            steps.value = await listExecutionSteps(row.id)
        } catch {
            steps.value = []
        } finally {
            stepsLoading.value = false
        }
        if (stepModalOpen.value) {
            logTask.value = stepTask.value
            logExecution.value = row
            logSteps.value = steps.value
            startLogPolling(row)
        }
    }

    // 打开执行步骤弹窗
    async function openStepModal(task: TaskListItem): Promise<void> {
        stepTask.value = task
        stepModalOpen.value = true
        await loadExecutions(task.id)
    }

    return {
        stepModalOpen,
        stepTask,
        executions,
        selectedExecutionId,
        steps,
        executionsLoading,
        stepsLoading,
        stepSummary,
        loadExecutions,
        selectExecution,
        openStepModal,
    }
}
