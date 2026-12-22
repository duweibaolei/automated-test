/**
 * 任务创建/编辑/导入弹窗与可选项状态
 * 职责：维护用例与环境下拉、创建/编辑/导入弹窗状态，编排创建任务（可选立即执行）、
 * 导入后刷新下拉、编辑详情回填与更新提交；提交成功后按页码规则刷新任务列表
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'
import {FIRST_PAGE_NUM} from '@/constants/common'
import {toTaskEditForm} from '../../config'
import type {TaskFormState, TaskListItem} from '../../../shared/types'

// 提交成功后联动任务分页与列表刷新（传 ref 与函数对象，保持同一响应式来源）
export interface TaskFormDeps {
    taskPage: Ref<number>
    loadTasks: () => Promise<void>
}

export function useTaskForm(deps: TaskFormDeps) {
    const {taskPage, loadTasks} = deps

    // 创建任务可选项
    const caseOptions = ref<TaskCaseOption[]>([])
    const envOptions = ref<SelectOption<Id>[]>([])

    // 创建/编辑/导入弹窗状态
    const createModalOpen = ref(false)
    const editModalOpen = ref(false)
    const editingTask = ref<TaskListItem | null>(null)
    const editingForm = ref<TaskFormState | null>(null)
    const importModalOpen = ref(false)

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

    return {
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
    }
}
