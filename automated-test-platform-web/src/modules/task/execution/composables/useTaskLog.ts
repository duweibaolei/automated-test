/**
 * 任务执行实时日志面板状态
 * 职责：维护日志筛选、当前任务/执行记录/步骤与 Redis 增量日志，
 * 控制执行中记录的 2 秒轮询，并在切换目标或终态时清理定时器
 *
 * @Author ByDWL
 */
import type {LogFilter} from '../config'
import type {ExecutionLog, ExecutionStepResult, TaskExecution, TaskListItem} from '../../shared/types'

export function useTaskLog() {
    // 执行步骤与实时日志面板（日志来自 Redis，执行中每 2 秒增量轮询）
    const logFilter = ref<LogFilter>(FILTER_ALL_VALUE)
    const logTask = ref<TaskListItem | null>(null)
    const logExecution = ref<TaskExecution | null>(null)
    const logSteps = ref<ExecutionStepResult[]>([])
    const logEntries = ref<ExecutionLog[]>([])
    const logLoading = ref(false)

    // 执行日志轮询定时器（仅执行中的记录开启）
    let logPollTimer: number | null = null

    // 停止执行日志轮询
    function stopLogPolling(): void {
        if (logPollTimer !== null) {
            window.clearInterval(logPollTimer)
            logPollTimer = null
        }
    }

    // 拉取执行日志；增量查询从已知最大序号之后获取，执行结束后停止轮询
    async function refreshExecutionLogs(execution: TaskExecution, incremental: boolean): Promise<void> {
        const afterSeq =
            incremental && logEntries.value.length > 0 ? logEntries.value[logEntries.value.length - 1].seq : 0
        try {
            const result = await listExecutionLogs(execution.id, afterSeq)
            if (logExecution.value?.id !== execution.id) {
                return
            }
            if (result.logs.length > 0) {
                logEntries.value = incremental ? [...logEntries.value, ...result.logs] : result.logs
            }
            if (result.finished) {
                stopLogPolling()
            }
        } catch {
            // 日志仅用于实时观察，拉取失败时静默忽略
        }
    }

    // 切换执行日志目标，执行中的记录每 2 秒增量轮询
    function startLogPolling(execution: TaskExecution | null): void {
        stopLogPolling()
        logEntries.value = []
        if (!execution) {
            return
        }
        void refreshExecutionLogs(execution, false)
        if (execution.status !== EXECUTION_STATUS.RUNNING && execution.status !== EXECUTION_STATUS.PENDING) {
            return
        }
        logPollTimer = window.setInterval(() => {
            void refreshExecutionLogs(execution, true)
        }, DEFAULT_POLL_INTERVAL_MS)
    }

    // 加载当前任务的执行步骤
    async function loadTaskLog(task: TaskListItem | null): Promise<void> {
        logTask.value = task
        logExecution.value = null
        logSteps.value = []
        logEntries.value = []
        stopLogPolling()
        if (!task) {
            return
        }
        logLoading.value = true
        try {
            const rows = await listTaskExecutions(task.id)
            if (rows.length === 0) {
                return
            }
            logExecution.value = rows[0]
            logSteps.value = await listExecutionSteps(rows[0].id)
            startLogPolling(rows[0])
        } catch {
            logExecution.value = null
            logSteps.value = []
        } finally {
            logLoading.value = false
        }
    }

    return {
        logFilter,
        logTask,
        logExecution,
        logSteps,
        logEntries,
        logLoading,
        stopLogPolling,
        startLogPolling,
        loadTaskLog,
    }
}
