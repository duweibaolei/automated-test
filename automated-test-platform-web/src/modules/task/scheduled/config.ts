/**
 * 定时任务表格、状态展示与表单配置
 *
 * @Author ByDWL
 */
import type {TableColumnsType} from 'ant-design-vue'
import type {Id, SelectOption} from '@/types/common'
import {DEFAULT_BROWSER_TYPE, DEFAULT_TASK_CONCURRENCY, DEFAULT_TASK_RETRY_COUNT} from '@/constants/task'
import {BROWSER_OPTIONS, CONCURRENCY_OPTIONS, CRON_PRESETS, RETRY_OPTIONS} from '../shared/config'
import type {BrowserType, TestTask} from '../shared/types'

// 定时任务编辑表单
export interface ScheduledTaskEditForm {
    taskId: Id
    taskName: string
    cronExpression: string
    envId?: Id
    browserType: BrowserType
    concurrency: number
    retryCount: number
}

// 定时任务启停标签
export function scheduledEnabledMeta(enabled?: boolean): { label: string; color: string } {
    return enabled === false ? {label: '停用', color: 'default'} : {label: '启用', color: 'success'}
}

// 任务 → 定时任务编辑表单
export function toScheduledEditForm(task: TestTask): ScheduledTaskEditForm {
    return {
        taskId: task.id,
        taskName: task.taskName,
        cronExpression: task.cronExpression ?? '',
        envId: task.envId,
        browserType: task.browserType,
        concurrency: task.concurrency,
        retryCount: task.retryTimes,
    }
}

// 定时任务列配置保留原 shared 表格的顺序、宽度与字段
export const SCHEDULED_TABLE_COLUMNS: TableColumnsType<TestTask> = [
    {title: '任务名称', dataIndex: 'taskName', key: 'taskName'},
    {title: 'CRON 表达式', dataIndex: 'cronExpression', key: 'cronExpression', width: 160},
    {title: '下次触发时间', dataIndex: 'nextFireTime', key: 'nextFireTime', width: 180},
    {title: '状态', dataIndex: 'enabled', key: 'enabled', width: 100},
    {title: '浏览器', dataIndex: 'browserType', key: 'browserType', width: 110},
    {title: '并发', dataIndex: 'concurrency', key: 'concurrency', width: 80},
    {title: '操作', key: 'action', width: 220},
]

// 定时任务列表内嵌弹窗的表单状态
export interface ScheduledFormState {
    taskId?: Id
    taskName: string
    cronExpression: string
    envId?: Id
    browserType: BrowserType
    concurrency: number
    retryCount: number
    caseIds: Id[]
}

// 构造新增定时任务表单默认值，环境仍取首个可选项
export function createScheduledForm(envOptions: SelectOption<Id>[]): ScheduledFormState {
    return {
        taskName: '',
        cronExpression: CRON_PRESETS[0]?.value ?? '',
        envId: envOptions[0]?.value,
        browserType: DEFAULT_BROWSER_TYPE,
        concurrency: DEFAULT_TASK_CONCURRENCY,
        retryCount: DEFAULT_TASK_RETRY_COUNT,
        caseIds: [],
    }
}

// 构造列表内嵌弹窗字段；CRON 预设标签与关联用例多选保留原插槽或选项行为
export function createScheduledFormFields(
    isEditing: boolean,
    envOptions: SelectOption<Id>[],
    caseOptions: SelectOption<Id>[],
): FieldSchema<ScheduledFormState>[] {
    return [
        {
            name: 'taskName',
            label: '任务名称',
            requiredMark: true,
            placeholder: '例如：每日冒烟测试',
        },
        {
            name: 'cronExpression',
            label: 'CRON 表达式',
            type: 'slot',
            requiredMark: true,
        },
        {
            name: 'envId',
            label: '执行环境',
            type: 'select',
            options: envOptions,
            span: 12,
            props: {allowClear: true},
        },
        {
            name: 'browserType',
            label: '浏览器',
            type: 'select',
            options: BROWSER_OPTIONS,
            span: 12,
            props: {allowClear: false},
        },
        {
            name: 'concurrency',
            label: '并发数',
            type: 'select',
            options: CONCURRENCY_OPTIONS,
            span: 12,
            props: {allowClear: false},
        },
        {
            name: 'retryCount',
            label: '失败重试次数',
            type: 'select',
            options: RETRY_OPTIONS,
            span: 12,
            props: {allowClear: false},
        },
        {
            name: 'caseIds',
            label: '关联用例',
            type: 'select',
            options: caseOptions,
            requiredMark: !isEditing,
            placeholder: '选择需要定时执行的用例',
            visible: !isEditing,
            props: {mode: 'multiple', allowClear: false},
        },
    ]
}
