/**
 * 任务执行配置：筛选、执行记录表格、统计卡与表单默认值
 *
 * @Author ByDWL
 */
import type {TableColumnsType} from 'ant-design-vue'
import type {AssertType} from '@/modules/testcase/shared/types'
import type {Id, SelectOption, StatCardItem} from '@/types/common'
import {ASSERT_TYPE_META} from '@/utils/status'
import {ASSERT_RESULT, LOG_FILTER, TASK_LOG_LEVEL, TASK_STATUS} from '@/constants/status'
import {DEFAULT_BROWSER_TYPE, TASK_CASE_SCOPE} from '@/constants/task'
import type {
    ExecutionStepResult,
    TaskCaseOption,
    TaskExecution,
    TaskFormState,
    TaskOverview,
    TestTask,
} from '../shared/types'

// 实时日志级别筛选项
export const TASK_LOG_LEVEL_OPTIONS: SelectOption<string>[] = [
    {label: '全部', value: FILTER_ALL_VALUE},
    {label: 'INFO', value: TASK_LOG_LEVEL.INFO},
    {label: 'WARN', value: TASK_LOG_LEVEL.WARN},
    {label: 'ERROR', value: TASK_LOG_LEVEL.ERROR},
]

// 实时日志级别展示元数据
const TASK_LOG_LEVEL_META: Record<string, { color: string; label: string }> = {
    [TASK_LOG_LEVEL.INFO]: {color: 'blue', label: 'INFO'},
    [TASK_LOG_LEVEL.WARN]: {color: 'orange', label: 'WARN'},
    [TASK_LOG_LEVEL.ERROR]: {color: 'red', label: 'ERROR'},
}

// 获取日志级别颜色与标签，未知级别回退为原值大写
export function taskLogLevelMeta(level: string): { color: string; label: string } {
    return TASK_LOG_LEVEL_META[level] ?? {color: 'default', label: level.toUpperCase()}
}

// 任务列表筛选
export type TaskFilter = 'all' | 'running' | 'completed' | 'pending'

// 步骤结果筛选
export type LogFilter = 'all' | 'pass' | 'fail'

// 任务筛选选项
export const TASK_FILTER_OPTIONS: SelectOption<TaskFilter>[] = [
    {label: '全部任务', value: FILTER_ALL_VALUE},
    {label: '执行中', value: TASK_STATUS.RUNNING},
    {label: '已完成', value: TASK_STATUS.COMPLETED},
    {label: '待执行', value: TASK_STATUS.PENDING},
]

// 步骤结果筛选选项
export const LOG_FILTER_OPTIONS: SelectOption<LogFilter>[] = [
    {label: '全部', value: FILTER_ALL_VALUE},
    {label: '通过', value: LOG_FILTER.PASS},
    {label: '失败', value: LOG_FILTER.FAIL},
]

// 任务进度条状态
const PROGRESS_STATUS: Record<string, 'success' | 'exception' | 'active' | 'normal'> = {
    [TASK_STATUS.FAILED]: 'exception',
    [TASK_STATUS.RUNNING]: 'active',
    [TASK_STATUS.COMPLETED]: 'success',
}

// 根据任务状态取进度条状态
export function progressStatus(task: TestTask): 'success' | 'exception' | 'active' | 'normal' {
    return PROGRESS_STATUS[task.status] ?? 'normal'
}

// 任务 → 编辑表单
export function toTaskEditForm(task: TestTask, caseIds: Id[]): TaskFormState {
    return {
        taskName: task.taskName,
        caseScope: TASK_CASE_SCOPE.CASE_SET,
        caseIds: [...caseIds],
        envId: task.envId,
        browserType: task.browserType,
        concurrency: task.concurrency,
        retryTimes: task.retryTimes,
        scheduled: Boolean(task.cronExpression),
        cronExpression: task.cronExpression ?? '',
    }
}

// 执行记录表格列
export const EXECUTION_COLUMNS: TableColumnsType<TaskExecution> = [
    {title: '用例', dataIndex: 'caseNo', key: 'case', width: 200},
    {title: '状态', dataIndex: 'status', key: 'status', width: 90},
    {title: '重试', dataIndex: 'retryIndex', key: 'retryIndex', width: 70},
    {title: '开始时间', dataIndex: 'startTime', key: 'startTime', width: 160},
    {title: '耗时', dataIndex: 'durationMs', key: 'durationMs', width: 90},
    {title: '操作', key: 'action', width: 110},
]

// 执行步骤表格列
export const STEP_RESULT_COLUMNS: TableColumnsType<ExecutionStepResult> = [
    {title: '步骤', dataIndex: 'stepOrder', key: 'stepOrder', width: 70},
    {title: '动作', dataIndex: 'actionType', key: 'actionType', width: 100},
    {title: '断言类型', dataIndex: 'assertType', key: 'assertType', width: 130},
    {title: '结果', dataIndex: 'assertResult', key: 'assertResult', width: 90},
    {title: '实际值', dataIndex: 'actualValue', key: 'actualValue'},
    {title: '耗时', dataIndex: 'durationMs', key: 'durationMs', width: 90},
    {title: '定位策略', dataIndex: 'locatorStrategy', key: 'locatorStrategy', width: 100},
]

// 步骤结果状态
export function stepResultMeta(result?: 0 | 1 | null): { label: string; color: string } {
    if (result === ASSERT_RESULT.PASS) {
        return {label: 'PASS', color: 'success'}
    }
    if (result === ASSERT_RESULT.FAIL) {
        return {label: 'FAIL', color: 'error'}
    }
    return {label: '—', color: 'default'}
}

// 断言类型文案
export function assertTypeLabel(type?: string): string {
    return type && type in ASSERT_TYPE_META ? ASSERT_TYPE_META[type as AssertType].label : '—'
}

// 任务概览统计卡
export function buildTaskOverviewCards(overview: TaskOverview): StatCardItem[] {
    return [
        {label: '执行中', value: overview.running},
        {label: '已完成', value: overview.completedToday},
        {label: '失败', value: overview.failedToday},
        {label: '待执行', value: overview.pending},
    ]
}

// 创建任务表单默认值
export function createTaskForm(envOptions: SelectOption<Id>[], cronPresets: SelectOption<string>[]): TaskFormState {
    return {
        taskName: '',
        caseScope: TASK_CASE_SCOPE.CASE_SET,
        caseIds: [],
        envId: envOptions[0]?.value,
        browserType: DEFAULT_BROWSER_TYPE,
        concurrency: 4,
        retryTimes: 2,
        scheduled: false,
        cronExpression: cronPresets[0]?.value,
    }
}

// 默认用例选择已移除：新建任务不预勾选用例，由提交校验「请至少选择一条用例」拦截空选
const TASK_CASE_SCOPE_OPTIONS: SelectOption<TaskFormState['caseScope']>[] = [
    {label: '按用例集', value: TASK_CASE_SCOPE.CASE_SET},
    {label: '按业务模块', value: TASK_CASE_SCOPE.MODULE},
    {label: '按业务链路', value: TASK_CASE_SCOPE.LINK},
]

// 创建与编辑任务字段；原弹窗仅显示必填星号，提交校验仍由父流程负责
export function createTaskFormFields(
    isEdit: boolean,
    envOptions: SelectOption<Id>[],
    browserOptions: SelectOption<string>[],
    concurrencyOptions: SelectOption<number>[],
    retryOptions: SelectOption<number>[],
    caseOptions: TaskCaseOption[],
    cronPresets: SelectOption<string>[],
): FieldSchema<TaskFormState>[] {
    return [
        {
            name: 'taskName',
            label: '任务名称',
            required: true,
            placeholder: '例如：登录模块专项验证',
        },
        {
            name: 'caseScope',
            label: '选择用例范围',
            type: 'radio',
            required: true,
            options: TASK_CASE_SCOPE_OPTIONS,
            visible: !isEdit,
        },
        {
            name: 'caseIds',
            label: '测试用例',
            type: 'checkbox',
            required: true,
            requiredMessage: '请至少选择一条用例',
            options: caseOptions.map((item) => ({
                label: `${item.caseNo} ${item.caseName}`,
                value: item.id,
            })),
            extra: (model) => `已选择 ${model.caseIds.length} 条用例`,
            props: {
                style: {display: 'flex', flexDirection: 'column', gap: '6px'},
            },
        },
        {
            name: 'envId',
            label: '执行环境',
            type: 'select',
            options: envOptions,
            span: 12,
        },
        {
            name: 'browserType',
            label: '浏览器',
            type: 'select',
            options: browserOptions,
            span: 12,
        },
        {
            name: 'concurrency',
            label: '并发数',
            type: 'select',
            options: concurrencyOptions,
            span: 12,
        },
        {
            name: 'retryTimes',
            label: '失败重试次数',
            type: 'select',
            options: retryOptions,
            span: 12,
        },
        {
            name: 'scheduled',
            type: 'checkbox',
            content: '保存为定时任务（按 CRON 周期执行）',
        },
        {
            name: 'cronExpression',
            label: 'CRON 表达式',
            type: isEdit ? 'input' : 'select',
            options: cronPresets,
            placeholder: isEdit ? '例如：0 0 2 * * ?' : undefined,
            // 字段仅在勾选定时后渲染，未渲染时 AntD 跳过校验，勾选后必填
            required: true,
            requiredMessage: '请填写 CRON 表达式',
            visible: (model) => model.scheduled,
        },
    ]
}
