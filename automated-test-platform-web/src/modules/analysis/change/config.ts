/**
 * 变更分析页面配置：筛选项、提交列定义与展示转换
 *
 * @Author ByDWL
 */
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'
import {TRIGGER_SOURCE} from '@/constants/status'
import {REGRESSION_TASK_NAME_MAX_LENGTH} from '@/constants/task'
import type {ChangeAnalysisFilterState} from './types'

// 触发来源筛选项
export const TRIGGER_FILTER_OPTIONS: SelectOption<AnalysisFilter>[] = [
    {label: '全部变更', value: FILTER_ALL_VALUE},
    {label: '自动触发', value: TRIGGER_SOURCE.AUTO},
    {label: '手动触发', value: TRIGGER_SOURCE.MANUAL},
]

// 变更列表筛选字段；仓库与分支的即时查询由页面 onChange 接入
export function createChangeAnalysisFilterFields(
    repoOptions: SelectOption<Id>[],
    branchOptions: SelectOption<string>[],
    branchLoading: boolean,
    repoId?: Id,
): FieldSchema<ChangeAnalysisFilterState>[] {
    return [
        {
            name: 'trigger',
            type: 'radio',
            options: TRIGGER_FILTER_OPTIONS,
            props: {buttonStyle: 'solid', optionType: 'button'},
        },
        {
            name: 'repoId',
            type: 'select',
            options: repoOptions,
            placeholder: '全部仓库',
            props: {
                allowClear: true,
                showSearch: true,
                optionFilterProp: 'label',
                style: {width: '200px'},
            },
        },
        {
            name: 'branch',
            type: 'select',
            options: branchOptions,
            placeholder: '全部分支',
            disabled: (model) => !model.repoId,
            props: {
                allowClear: true,
                showSearch: true,
                loading: branchLoading,
                style: {width: '200px'},
                notFoundContent: repoId ? '该仓库暂无已入库或已同步分支' : '请先选择仓库',
            },
        },
    ]
}

// 风险等级调整选项
export const RISK_LEVEL_OPTIONS: SelectOption<RiskLevel>[] = (['high', 'medium', 'low'] as RiskLevel[]).map(
    (value) => ({label: RISK_LEVEL_META[value].label, value}),
)

// 手动分析表单；必填星号沿用原视觉提示，提交校验仍由父级流程负责
export const MANUAL_ANALYSIS_FORM_FIELDS: FieldSchema<ManualAnalysisForm>[] = [
    {
        name: 'repoId',
        label: 'Git 仓库',
        type: 'select',
        requiredMark: true,
        placeholder: '请选择仓库',
        props: {allowClear: true},
    },
    {
        name: 'branch',
        label: '分支',
        requiredMark: true,
        placeholder: '如 feature/user-auth',
    },
    {
        name: 'startCommitHash',
        label: '起始提交',
        placeholder: '如 f1e2d3c',
        span: 12,
    },
    {
        name: 'endCommitHash',
        label: '截止提交',
        placeholder: '如 a3f2d1e',
        span: 12,
    },
    {
        name: 'commitMessage',
        label: '变更说明',
        type: 'textarea',
        placeholder: '选填，提供给启发式分析作为上下文',
        props: {rows: 3},
    },
    {
        name: 'manualDescription',
        label: '手动说明',
        type: 'textarea',
        placeholder: '选填，随分析记录保存，供评审时参考',
        props: {rows: 2, maxlength: 2000, showCount: true},
    },
]

// 新增人工影响范围表单，保留父级对名称与路径的 trim 校验
export interface ManualScopeFormState {
    scopeType: ScopeType
    scopeName: string
    scopePath: string
    reason: string
}

export const MANUAL_SCOPE_FORM_FIELDS: FieldSchema<ManualScopeFormState>[] = [
    {name: 'scopeType', label: '范围类型', type: 'select', requiredMark: true},
    {
        name: 'scopeName',
        label: '范围名称',
        requiredMark: true,
        props: {maxlength: 256},
    },
    {
        name: 'scopePath',
        label: '范围路径',
        requiredMark: true,
        props: {maxlength: 512},
    },
    {
        name: 'reason',
        label: '新增原因',
        type: 'textarea',
        props: {rows: 3, maxlength: 500},
    },
]

// 回归任务名称仅用于弹窗输入，空值表示由后端使用默认名称
export interface RegressionTaskFormState {
    taskName: string
}

export const REGRESSION_TASK_FORM_FIELDS: FieldSchema<RegressionTaskFormState>[] = [
    {
        name: 'taskName',
        label: '任务名称',
        placeholder: '默认按分析编号生成',
        props: {maxlength: REGRESSION_TASK_NAME_MAX_LENGTH, allowClear: true},
        extra: '留空则使用默认名称',
    },
]

// 圈选调整原因；空字符串在提交时转换为 undefined
export interface ScopeSelectionFormState {
    reason: string
}

export const SCOPE_SELECTION_FORM_FIELDS: FieldSchema<ScopeSelectionFormState>[] = [
    {
        name: 'reason',
        type: 'textarea',
        props: {rows: 3, maxlength: 500, placeholder: '请填写调整原因（选填）'},
    },
]

// 风险调整表单状态；当前等级仅用于插槽展示，不进入提交载荷
export interface RiskAdjustFormState extends RiskAdjustForm {
    currentLevel: string
}

// 构造风险调整表单值，当前等级插槽不读取该占位字段
export function createRiskAdjustForm(currentLevel?: RiskLevel): RiskAdjustFormState {
    return {
        riskLevelManual: currentLevel,
        riskAdjustReason: '',
        currentLevel: '',
    }
}

// 当前等级保留状态标签插槽；必填仅显示星号，未选择时仍由弹窗原逻辑提示
export const RISK_ADJUST_FIELDS: FieldSchema<RiskAdjustFormState>[] = [
    {name: 'currentLevel', label: '当前生效等级', type: 'slot'},
    {
        name: 'riskLevelManual',
        label: '调整为',
        type: 'select',
        options: RISK_LEVEL_OPTIONS,
        placeholder: '请选择风险等级',
        requiredMark: true,
        props: {allowClear: false},
    },
    {
        name: 'riskAdjustReason',
        label: '调整原因',
        type: 'textarea',
        placeholder: '选填，说明人工调整依据',
        props: {rows: 3},
    },
]

// 分析详情只读字段；提交范围、触发来源和风险三元组保留同名插槽
export const ANALYSIS_DETAIL_DESCRIPTION_FIELDS: FieldSchema<ChangeAnalysis>[] = [
    {
        name: 'branch',
        label: '分支',
        formatter: (value) => formatNullableText(value as string | null | undefined),
    },
    {name: 'startCommitHash', label: '提交范围'},
    {name: 'triggerSource', label: '触发来源'},
    {name: 'riskLevel', label: '风险等级（AI / 人工 / 生效）'},
    {
        name: 'createdAt',
        label: '创建时间',
        formatter: (value) => formatDateTimeOrUnknown(value as string | null | undefined),
    },
    {
        name: 'updatedAt',
        label: '更新时间',
        formatter: (value) => formatDateTimeOrUnknown(value as string | null | undefined),
    },
    {
        name: 'riskAdjustReason',
        label: '风险调整原因',
        formatter: (value) => formatText(value as string | null | undefined, '未知'),
        visible: (analysis) => Boolean(analysis.riskAdjustReason),
    },
]

// 详情关联提交表格列
export const DETAIL_COMMIT_COLUMNS: TableColumnsType<GitCommit> = [
    {title: '提交', dataIndex: 'commitHash', key: 'commitHash', width: 120},
    {title: '提交信息', dataIndex: 'commitMessage', key: 'commitMessage'},
    {title: '作者', dataIndex: 'authorName', key: 'authorName', width: 110},
    {title: '变更规模', key: 'changeSize', width: 180},
    {title: '提交时间', dataIndex: 'commitTime', key: 'commitTime', width: 150},
]

// 筛选值转后端参数
export function triggerSourceParam(filter: AnalysisFilter): AnalysisTriggerSource | undefined {
    return filter === FILTER_ALL_VALUE ? undefined : filter
}

// 生效风险等级：手动调整优先，缺失返回 undefined
export function effectiveRiskLevel(analysis: ChangeAnalysis): RiskLevel | undefined {
    return analysis.riskLevelManual ?? analysis.riskLevel
}

// 判断影响范围是否纳入回归
export function isScopeIncluded(scope: AffectedScope): boolean {
    return scope.selectedForRegression === NUMERIC_FLAG_TRUE
}

// 回归入选结论文案
export function scopeSelectionLabel(scope: AffectedScope): string {
    return isScopeIncluded(scope) ? '已入选回归' : '未入选回归'
}

// 回归入选原因，优先使用后端按影响类型推导的结论
export function scopeSelectionReason(scope: AffectedScope): string {
    return formatNullableText(scope.selectionReason)
}

// 提交范围文案，字段缺失显示「未知」
export function formatCommitRange(analysis: ChangeAnalysis): string {
    return `${formatNullableText(analysis.startCommitHash)} → ${formatNullableText(analysis.endCommitHash)}`
}

// 变更规模文案，字段缺失显示「未知」
export function formatChangeSize(commit: GitCommit): string {
    return formatSizeParts(commit.additions, commit.deletions, commit.changedFiles)
}
