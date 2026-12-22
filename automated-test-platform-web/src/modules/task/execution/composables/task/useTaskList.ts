/**
 * 任务列表标签页状态与任务行操作
 * 职责：维护任务分页/筛选/概览，编排暂停、恢复、终止、执行、重跑、删除与查看报告；
 * 列表刷新时保留日志面板正在观察的任务，运行任务后联动步骤弹窗刷新执行记录
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'
import type {Id} from '@/types/common'
import {ROUTE_NAMES, ROUTE_QUERY_KEYS} from '@/constants/route'
import {FIRST_PAGE_NUM} from '@/constants/common'
import type {TaskFilter} from '../../config'
import type {TaskListItem, TaskOverview, TestTask} from '../../../shared/types'

// 列表刷新与运行态联动所需的日志面板/步骤弹窗引用（传 ref 与函数对象，保持同一响应式来源）
export interface TaskListDeps {
    logTask: Ref<TaskListItem | null>
    loadTaskLog: (task: TaskListItem | null) => Promise<void>
    stepModalOpen: Ref<boolean>
    stepTask: Ref<TaskListItem | null>
    loadExecutions: (taskId: Id) => Promise<void>
}

export function useTaskList(deps: TaskListDeps) {
    const {logTask, loadTaskLog, stepModalOpen, stepTask, loadExecutions} = deps
    const router = useRouter()

    // 任务列表状态
    const tasks = ref<TaskListItem[]>([])
    const taskTotal = ref(0)
    const taskFilter = ref<TaskFilter>(FILTER_ALL_VALUE)
    const taskPage = ref(FIRST_PAGE_NUM)
    const taskLoading = ref(false)
    const taskError = ref('')

    // 任务概览（后端按状态统计全库数据）
    const taskOverview = ref<TaskOverview>({
        running: 0,
        pending: 0,
        completedToday: 0,
        failedToday: 0,
    })

    // 后端任务 → 列表项
    function toListItem(task: TestTask): TaskListItem {
        return {
            ...task,
            browserLabel: BROWSER_LABEL[task.browserType] ?? task.browserType,
        }
    }

    // 加载任务列表
    async function loadTasks(): Promise<void> {
        taskLoading.value = true
        taskError.value = ''
        try {
            const [result, overview] = await Promise.all([
                pageTasks({
                    pageNum: taskPage.value,
                    pageSize: COMPACT_PAGE_SIZE,
                    status: taskFilter.value === FILTER_ALL_VALUE ? undefined : taskFilter.value,
                }),
                getTaskOverview().catch(() => null),
            ])
            tasks.value = result.data.map(toListItem)
            taskTotal.value = result.total
            if (overview) {
                taskOverview.value = overview
            }
            // 刷新列表时保留用户正在观察的任务，选中项已被删除或过滤掉时才回退到首条
            const current = logTask.value
            const retained = current ? tasks.value.find((item) => item.id === current.id) : undefined
            const next = retained ?? tasks.value[0] ?? null
            if (retained) {
                logTask.value = retained
            } else {
                await loadTaskLog(next)
            }
        } catch {
            tasks.value = []
            taskTotal.value = 0
            taskError.value = '任务列表加载失败'
            await loadTaskLog(null)
        } finally {
            taskLoading.value = false
        }
    }

    // 任务操作
    async function pauseTask(task: TaskListItem): Promise<void> {
        try {
            await pauseTestTask(task.id)
            message.success(`${task.taskNo} 已暂停`)
            await loadTasks()
        } catch {
            // 统一请求层已提示错误
        }
    }

    async function resumeTask(task: TaskListItem): Promise<void> {
        try {
            await resumeTestTask(task.id)
            message.success(`${task.taskNo} 已恢复`)
            await loadTasks()
        } catch {
            // 统一请求层已提示错误
        }
    }

    async function stopTask(task: TaskListItem): Promise<void> {
        try {
            await cancelTask(task.id)
            message.success(`${task.taskNo} 已提交终止`)
            await loadTasks()
        } catch {
            // 统一请求层已提示错误
        }
    }

    async function runTask(task: TaskListItem): Promise<void> {
        try {
            await triggerTask(task.id)
            message.success(`${task.taskNo} 已提交执行`)
            await loadTasks()
            if (stepModalOpen.value && stepTask.value?.id === task.id) {
                await loadExecutions(task.id)
            }
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 重新执行任务（同一任务递增执行次数，完成后追加新报告）
    async function rerunTask(task: TaskListItem): Promise<void> {
        try {
            await rerunTestTask(task.id)
            message.success(`${task.taskNo} 已提交重新执行，完成后将生成新报告`)
            await loadTasks()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 重跑任务下全部失败用例
    async function rerunFailed(task: TaskListItem): Promise<void> {
        try {
            await rerunFailedCases(task.id)
            message.success(`${task.taskNo} 的失败用例已提交重跑，完成后将生成新报告`)
            await loadTasks()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 查看任务报告（按 taskId 查询，无报告时提示尚未生成）
    async function viewReport(task: TaskListItem): Promise<void> {
        try {
            const page = await pageReports({pageNum: FIRST_PAGE_NUM, pageSize: FETCH_SINGLE_PAGE_SIZE, taskId: task.id})
            if (page.data.length === 0) {
                message.info(`${task.taskNo} 的报告尚未生成，执行完成后自动生成`)
                return
            }
            await router.push({
                name: ROUTE_NAMES.REPORTS,
                query: {[ROUTE_QUERY_KEYS.TASK_ID]: task.id},
            })
        } catch {
            // 统一请求层已提示错误
        }
    }

    async function removeTask(task: TaskListItem): Promise<void> {
        try {
            await deleteTestTask(task.id)
            message.success(`${task.taskNo} 已删除`)
            if (tasks.value.length === 1 && taskPage.value > 1) {
                taskPage.value -= 1
            } else {
                await loadTasks()
            }
        } catch {
            // 统一请求层已提示错误
        }
    }

    return {
        tasks,
        taskTotal,
        taskFilter,
        taskPage,
        taskLoading,
        taskError,
        taskOverview,
        loadTasks,
        pauseTask,
        resumeTask,
        stopTask,
        runTask,
        rerunTask,
        rerunFailed,
        viewReport,
        removeTask,
    }
}
