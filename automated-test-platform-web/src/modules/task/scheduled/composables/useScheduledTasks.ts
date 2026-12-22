/**
 * 定时任务面板状态与行为组合
 * 职责：维护定时任务分页列表、新增/编辑表单弹窗以及启停、删除操作
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'
import {FIRST_PAGE_NUM} from '@/constants/common'
import {COMPACT_PAGE_SIZE} from '@/constants/pagination'
import {TASK_CASE_SCOPE} from '@/constants/task'
import type {Id, SelectOption} from '@/types/common'
import type {TaskCaseOption, TestTask} from '../../shared/types'
import type {ScheduledFormState} from '../config'
import {createScheduledForm, createScheduledFormFields, scheduledEnabledMeta, toScheduledEditForm} from '../config'

/** 定时任务面板组合上下文 */
export function useScheduledTasks(envOptions: Ref<SelectOption<Id>[]>, caseOptions: Ref<TaskCaseOption[]>) {
    // 每页条数
    const PAGE_SIZE = COMPACT_PAGE_SIZE

    // 定时任务行
    const rows = ref<TestTask[]>([])
    const total = ref(0)
    const page = ref(FIRST_PAGE_NUM)
    const loading = ref(false)
    const errorMessage = ref('')

    // 表单状态
    const formOpen = ref(false)
    const submitting = ref(false)
    const form = reactive<ScheduledFormState>(createScheduledForm(envOptions.value))

    const caseSelectOptions = computed(() =>
        caseOptions.value.map((item) => ({label: `${item.caseNo} ${item.caseName}`, value: item.id})),
    )

    const formFields = computed(() =>
        createScheduledFormFields(Boolean(form.taskId), envOptions.value, caseSelectOptions.value),
    )

    const modalTitle = computed(() => (form.taskId ? '编辑定时任务' : '新增定时任务'))

    const cellRenderers = {
        nextFireTime: displayCell<TestTask>((record) => record.nextFireTime, 'datetime', '—'),
        enabled: tagCell<TestTask>(
            (record) => scheduledEnabledMeta(record.enabled).label,
            (record) => scheduledEnabledMeta(record.enabled).color,
        ),
        browserType: textCell<TestTask>((record) => BROWSER_LABEL[record.browserType] ?? record.browserType),
    }

    // 判断表格行记录是否为任务模型
    function isTestTask(value: unknown): value is TestTask {
        if (typeof value !== 'object' || value === null) {
            return false
        }
        const record = value as Record<string, unknown>
        return typeof record.id === 'string' && typeof record.taskNo === 'string' && typeof record.taskName === 'string'
    }

    // 表格行记录转任务模型，不符合任务字段约定时直接报错
    function asTask(record: Record<string, unknown>): TestTask {
        if (!isTestTask(record)) {
            throw new Error('定时任务行数据格式不正确')
        }
        return record
    }

    // 加载定时任务分页
    async function load(): Promise<void> {
        loading.value = true
        errorMessage.value = ''
        try {
            const result = await pageTasks({
                triggerSource: 'scheduled',
                pageNum: page.value,
                pageSize: PAGE_SIZE,
            })
            rows.value = result.data
            total.value = result.total
        } catch {
            rows.value = []
            total.value = 0
            errorMessage.value = '定时任务加载失败'
        } finally {
            loading.value = false
        }
    }

    // 打开新增弹窗
    function openCreate(): void {
        Object.assign(form, createScheduledForm(envOptions.value))
        formOpen.value = true
    }

    // 打开编辑弹窗
    function openEdit(task: TestTask): void {
        Object.assign(form, toScheduledEditForm(task), {caseIds: []})
        formOpen.value = true
    }

    // 校验表单
    function validate(): boolean {
        if (!form.taskName.trim()) {
            message.warning('请填写任务名称')
            return false
        }
        if (!form.cronExpression.trim()) {
            message.warning('请填写 CRON 表达式')
            return false
        }
        if (!form.taskId && form.caseIds.length === 0) {
            message.warning('请至少选择一条用例')
            return false
        }
        return true
    }

    // 提交表单
    async function submit(): Promise<void> {
        if (!validate()) {
            return
        }
        submitting.value = true
        try {
            if (form.taskId) {
                await updateTestTask(form.taskId, {
                    taskName: form.taskName,
                    envId: form.envId,
                    browserType: form.browserType,
                    concurrency: form.concurrency,
                    retryCount: form.retryCount,
                    scheduleCron: form.cronExpression,
                })
                message.success('定时任务已更新')
            } else {
                await createTask({
                    taskName: form.taskName,
                    caseScope: TASK_CASE_SCOPE.CASE_SET,
                    caseIds: form.caseIds,
                    envId: form.envId,
                    browserType: form.browserType,
                    concurrency: form.concurrency,
                    retryTimes: form.retryCount,
                    scheduled: true,
                    cronExpression: form.cronExpression,
                })
                message.success('定时任务已创建')
            }
            formOpen.value = false
            if (page.value !== FIRST_PAGE_NUM) {
                page.value = FIRST_PAGE_NUM
            } else {
                await load()
            }
        } catch {
            // 统一请求层已提示错误
        } finally {
            submitting.value = false
        }
    }

    // 启用/停用
    async function toggleEnabled(task: TestTask): Promise<void> {
        try {
            if (task.enabled === false) {
                await enableTestTask(task.id)
                message.success('定时任务已启用')
            } else {
                await disableTestTask(task.id)
                message.success('定时任务已停用')
            }
            await load()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 删除
    async function removeTask(task: TestTask): Promise<void> {
        try {
            await deleteTestTask(task.id)
            message.success('定时任务已删除')
            // 当前页删空且不在第一页时页码回退，watch(page) 会触发重新加载
            if (rows.value.length === 1 && page.value > 1) {
                page.value -= 1
            } else {
                await load()
            }
        } catch {
            // 统一请求层已提示错误
        }
    }

    watch(page, () => {
        void load()
    })

    onMounted(() => {
        void load()
    })

    return {
        PAGE_SIZE,
        rows,
        total,
        page,
        loading,
        errorMessage,
        formOpen,
        submitting,
        form,
        formFields,
        modalTitle,
        cellRenderers,
        asTask,
        openCreate,
        openEdit,
        submit,
        toggleEnabled,
        removeTask,
    }
}
