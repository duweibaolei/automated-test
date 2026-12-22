/**
 * 测试任务中心页面状态组合入口
 * 职责：组合任务列表与表单、实时日志、执行记录、执行节点、调试抽屉子 composable，
 * 保留筛选分页 watcher、首屏加载顺序与跨子域刷新互斥，并聚合原有全部导出名称
 * 说明：任务暂停/恢复、编辑、删除、重跑、失败用例重跑、查看报告与用例导入已接真实接口；
 * 其余后端未提供的能力只提示未实现。
 *
 * @Author ByDWL
 */
import {FIRST_PAGE_NUM} from '@/constants/common'
import {COMPACT_PAGE_SIZE} from '@/constants/pagination'
import {useTaskLog} from './composables/useTaskLog'
import {useTaskExecutions} from './composables/useTaskExecutions'
import {useExecNodes} from './composables/useExecNodes'
import {useTaskDebug} from './composables/useTaskDebug'
import {useTaskList} from './composables/task/useTaskList'
import {useTaskForm} from './composables/task/useTaskForm'

export function useTaskCenter() {
    // 实时日志面板（执行记录弹窗同步复用同一组日志状态与轮询）
    const {
        logFilter,
        logTask,
        logExecution,
        logSteps,
        logEntries,
        logLoading,
        stopLogPolling,
        startLogPolling,
        loadTaskLog,
    } = useTaskLog()

    // 执行记录、步骤结果与步骤弹窗（加载/切换记录时同步回写日志面板）
    const {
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
    } = useTaskExecutions({logTask, logExecution, logSteps, startLogPolling})

    // 执行节点表格、概览、伸缩配置与节点弹窗
    const {
        nodes,
        nodeFilter,
        nodeLoading,
        nodeOverview,
        scalingConfig,
        nodeModalOpen,
        editingNode,
        openCreateNode,
        submitNodeForm,
        loadNodes,
        loadScalingConfig,
        saveScalingConfig,
        checkNode,
        checkAllNodes,
        enableNode,
        disableNode,
        editNode,
        removeNode,
    } = useExecNodes()

    // 单步调试抽屉宿主状态
    const {debugDrawerOpen, debugExecution, openDebugDrawer} = useTaskDebug()

    // 任务列表、概览与任务行操作（运行态联动步骤弹窗刷新，列表刷新保留日志观察项）
    const {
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
    } = useTaskList({logTask, loadTaskLog, stepModalOpen, stepTask, loadExecutions})

    // 创建/编辑/导入弹窗、下拉可选项与表单提交编排（成功后联动任务分页与列表刷新）
    const {
        caseOptions,
        envOptions,
        createModalOpen,
        editModalOpen,
        editingTask,
        editingForm,
        importModalOpen,
        loadCreateOptions,
        submitCreateForm,
        onCasesImported,
        openEditTask,
        submitEditForm,
    } = useTaskForm({taskPage, loadTasks})

    watch(taskFilter, () => {
        if (taskPage.value !== FIRST_PAGE_NUM) {
            taskPage.value = FIRST_PAGE_NUM
        } else {
            void loadTasks()
        }
    })

    watch(taskPage, () => {
        void loadTasks()
    })

    onMounted(() => {
        void loadTasks()
        void loadNodes()
        void loadScalingConfig()
        void loadCreateOptions()
    })

    onUnmounted(stopLogPolling)

    // 重跑当前执行记录对应的失败用例（节点以整条用例为粒度）
    async function rerunFailedSteps(): Promise<void> {
        const task = stepTask.value
        if (!task) {
            return
        }
        try {
            await rerunFailedCases(task.id, selectedExecutionId.value)
            message.success('已提交失败步骤所属用例的重跑，完成后将生成新报告')
            await loadTasks()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 定时任务由 ScheduledTaskTab 自行对接真实接口
    function exportStepReport(): void {
        message.info('报告导出后端接口未实现')
    }

    function testNodeConnection(): void {
        message.info('节点连通性测试后端接口未实现')
    }

    return {
        tasks,
        taskFilter,
        taskPage,
        taskPageSize: COMPACT_PAGE_SIZE,
        taskTotal,
        taskLoading,
        taskError,
        taskOverview,
        logFilter,
        logTask,
        logExecution,
        logSteps,
        logEntries,
        logLoading,
        nodes,
        nodeFilter,
        nodeLoading,
        nodeOverview,
        scalingConfig,
        caseOptions,
        envOptions,
        createModalOpen,
        editModalOpen,
        editingTask,
        editingForm,
        importModalOpen,
        stepModalOpen,
        nodeModalOpen,
        editingNode,
        openCreateNode,
        debugDrawerOpen,
        debugExecution,
        stepTask,
        executions,
        selectedExecutionId,
        steps,
        executionsLoading,
        stepsLoading,
        stepSummary,
        loadTasks,
        submitCreateForm,
        onCasesImported,
        submitNodeForm,
        pauseTask,
        resumeTask,
        stopTask,
        runTask,
        rerunTask,
        rerunFailed,
        viewReport,
        openEditTask,
        submitEditForm,
        removeTask,
        openStepModal,
        openDebugDrawer,
        selectExecution,
        checkNode,
        checkAllNodes,
        enableNode,
        disableNode,
        saveScalingConfig,
        editNode,
        removeNode,
        exportStepReport,
        rerunFailedSteps,
        testNodeConnection,
    }
}
