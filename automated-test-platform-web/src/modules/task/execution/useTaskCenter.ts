/**
 * 测试任务中心页面状态
 * 职责：串联任务分页、执行记录与执行节点的真实接口，维护筛选分页与弹窗状态
 * 说明：任务暂停/恢复、编辑、删除、重跑、失败用例重跑、查看报告与用例导入已接真实接口；
 * 其余后端未提供的能力只提示未实现。
 *
 * @Author ByDWL
 */
import type {LogFilter, TaskFilter} from './config'
import {toTaskEditForm} from './config'
import {ROUTE_NAMES, ROUTE_QUERY_KEYS} from '@/constants/route'
import {FIRST_PAGE_NUM} from '@/constants/common'
import {ASSERT_RESULT} from '@/constants/status'
import type {ExecNodeFilter} from '../node/config'

// 空节点概览
function emptyNodeOverview(): ExecNodeOverview {
    return {
        total: 0,
        healthy: 0,
        disabled: 0,
        offline: 0,
        totalConcurrency: 0,
        runningExecutions: 0,
        queuedExecutions: 0,
        minInstances: DEFAULT_MIN_INSTANCES,
        maxInstances: DEFAULT_MAX_INSTANCES,
        nodes: [],
    }
}

export function useTaskCenter() {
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

    // 执行节点状态
    const nodes = ref<ExecNode[]>([])
    const nodeFilter = ref<ExecNodeFilter>(FILTER_ALL_VALUE)
    const nodeLoading = ref(false)
    const nodeOverview = ref<ExecNodeOverview>(emptyNodeOverview())
    const scalingConfig = ref<ExecScalingConfig>({
        minInstances: DEFAULT_MIN_INSTANCES,
        maxInstances: DEFAULT_MAX_INSTANCES,
    })

    const filteredNodes = computed(() => {
        const map: Record<ExecNodeFilter, (node: ExecNode) => boolean> = {
            all: () => true,
            online: (node) => node.status === NODE_STATUS.HEALTHY || node.status === NODE_STATUS.BUSY,
            offline: (node) => node.status === NODE_STATUS.OFFLINE,
            busy: (node) => node.status === NODE_STATUS.BUSY,
            disabled: (node) => node.status === NODE_STATUS.DISABLED,
        }
        return nodes.value.filter(map[nodeFilter.value])
    })

    // 创建任务可选项
    const caseOptions = ref<TaskCaseOption[]>([])
    const envOptions = ref<SelectOption<Id>[]>([])

    // 弹窗状态
    const createModalOpen = ref(false)
    const editModalOpen = ref(false)
    const editingTask = ref<TaskListItem | null>(null)
    const editingForm = ref<TaskFormState | null>(null)
    const importModalOpen = ref(false)
    const stepModalOpen = ref(false)
    const nodeModalOpen = ref(false)
    // 正在编辑的节点，为空表示新增
    const editingNode = ref<ExecNode | null>(null)
    const debugDrawerOpen = ref(false)
    const debugExecution = ref<TaskExecution | null>(null)

    // 执行记录与步骤
    const stepTask = ref<TaskListItem | null>(null)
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

    // 后端任务 → 列表项
    function toListItem(task: TestTask): TaskListItem {
        return {
            ...task,
            browserLabel: BROWSER_LABEL[task.browserType] ?? task.browserType,
        }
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

    // 加载执行节点与概览，并把运行态在飞数合并到节点卡片
    async function loadNodes(): Promise<void> {
        nodeLoading.value = true
        try {
            const [rows, overview] = await Promise.all([listExecNodes(), getExecNodeOverview().catch(() => null)])
            if (overview) {
                nodeOverview.value = overview
                const runtime = new Map(overview.nodes.map((item) => [item.id, item] as const))
                nodes.value = rows.map((node) => ({
                    ...node,
                    inFlight: runtime.get(node.id)?.inFlight ?? 0,
                }))
            } else {
                nodes.value = rows
            }
        } catch {
            nodes.value = []
        } finally {
            nodeLoading.value = false
        }
    }

    // 加载伸缩配置
    async function loadScalingConfig(): Promise<void> {
        try {
            scalingConfig.value = await getScalingConfig()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 保存伸缩配置并刷新概览
    async function saveScalingConfig(payload: { minInstances: number; maxInstances: number }): Promise<void> {
        try {
            await updateScalingConfig(payload)
            message.success('实例数配置已保存')
            await Promise.all([loadScalingConfig(), loadNodes()])
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 加载用例与环境下拉
    async function loadCreateOptions(): Promise<void> {
        try {
            const result = await pageTestCases({pageNum: FIRST_PAGE_NUM, pageSize: FETCH_ALL_PAGE_SIZE})
            caseOptions.value = result.data.map((item) => ({
                id: item.id,
                caseNo: item.caseNo,
                caseName: item.caseName,
                source: item.source,
            }))
        } catch {
            caseOptions.value = []
        }
        try {
            const result = await pageEnvironments({
                pageNum: FIRST_PAGE_NUM,
                pageSize: FETCH_ALL_PAGE_SIZE,
                status: NUMERIC_FLAG_TRUE,
            })
            envOptions.value = result.data.map((item) => ({label: item.envName, value: item.id}))
        } catch {
            envOptions.value = []
        }
    }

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

    // 创建任务
    async function submitCreateForm(form: TaskFormState, runNow: boolean): Promise<void> {
        if (!form.taskName.trim()) {
            message.warning('请填写任务名称')
            return
        }
        if (form.caseIds.length === 0) {
            message.warning('请至少选择一条用例')
            return
        }
        try {
            const id = await createTask(form)
            if (runNow) {
                try {
                    await triggerTask(id)
                } catch {
                    // 触发失败由统一请求层提示，此处保留已创建的任务
                }
            }
            createModalOpen.value = false
            message.success(runNow ? '任务已创建并提交执行' : '任务已创建为待执行')
            if (taskPage.value !== FIRST_PAGE_NUM) {
                taskPage.value = FIRST_PAGE_NUM
            } else {
                await loadTasks()
            }
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 导入完成后刷新用例下拉
    async function onCasesImported(): Promise<void> {
        importModalOpen.value = false
        await loadCreateOptions()
    }

    // 打开新增节点弹窗
    function openCreateNode(): void {
        editingNode.value = null
        nodeModalOpen.value = true
    }

    // 注册或更新执行节点
    async function submitNodeForm(form: ExecNodeFormState): Promise<void> {
        if (!form.nodeName.trim() || !form.nodeHost.trim()) {
            message.warning('请填写节点名称与主机地址')
            return
        }
        try {
            const payload = {
                nodeName: form.nodeName,
                nodeHost: form.nodeHost,
                nodePort: form.nodePort,
                browsers: form.browsers,
                maxConcurrency: form.maxConcurrency,
            }
            if (editingNode.value) {
                await updateExecNode(editingNode.value.id, payload)
                message.success('执行节点已更新')
            } else {
                await registerExecNode(payload)
                message.success('执行节点已注册')
            }
            nodeModalOpen.value = false
            editingNode.value = null
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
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

    // 打开编辑弹窗并回填任务详情
    async function openEditTask(task: TaskListItem): Promise<void> {
        try {
            const detail = await getTaskDetail(task.id)
            editingTask.value = task
            editingForm.value = toTaskEditForm(detail, detail.caseIds)
            editModalOpen.value = true
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 保存任务编辑
    async function submitEditForm(form: TaskFormState): Promise<void> {
        if (!form.taskName.trim()) {
            message.warning('请填写任务名称')
            return
        }
        if (form.caseIds.length === 0) {
            message.warning('请至少选择一条用例')
            return
        }
        if (!editingTask.value) {
            return
        }
        try {
            await updateTestTask(editingTask.value.id, {
                taskName: form.taskName,
                envId: form.envId || undefined,
                browserType: form.browserType,
                concurrency: form.concurrency,
                retryCount: form.retryTimes,
                scheduleCron: form.scheduled ? (form.cronExpression ?? '') : '',
                caseIds: form.caseIds,
            })
            editModalOpen.value = false
            editingTask.value = null
            editingForm.value = null
            message.success('任务已更新')
            await loadTasks()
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

    async function openStepModal(task: TaskListItem): Promise<void> {
        stepTask.value = task
        stepModalOpen.value = true
        await loadExecutions(task.id)
    }

    // 从一条执行记录打开单步调试抽屉
    function openDebugDrawer(row: TaskExecution): void {
        debugExecution.value = row
        debugDrawerOpen.value = true
    }

    // 执行节点操作
    async function checkNode(node: ExecNode): Promise<void> {
        try {
            await heartbeatExecNode(node.id)
            message.success(`已向 ${node.nodeName} 发送心跳`)
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    async function checkAllNodes(): Promise<void> {
        const targets = nodes.value.filter((node) => node.status !== NODE_STATUS.DISABLED)
        if (targets.length === 0) {
            return
        }
        try {
            await Promise.all(targets.map((node) => heartbeatExecNode(node.id)))
            message.success('已批量发送心跳检测')
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 启用节点
    async function enableNode(node: ExecNode): Promise<void> {
        try {
            await enableExecNode(node.id)
            message.success(`${node.nodeName} 已启用`)
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 停用节点
    async function disableNode(node: ExecNode): Promise<void> {
        try {
            await disableExecNode(node.id)
            message.success(`${node.nodeName} 已停用`)
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 打开编辑节点弹窗
    function editNode(node: ExecNode): void {
        editingNode.value = node
        nodeModalOpen.value = true
    }

    // 删除执行节点
    async function removeNode(node: ExecNode): Promise<void> {
        try {
            await deleteExecNode(node.id)
            message.success(`${node.nodeName} 已删除`)
            await loadNodes()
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
        nodes: filteredNodes,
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
