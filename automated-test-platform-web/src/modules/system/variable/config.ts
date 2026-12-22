/**
 * 环境变量表格、环境选项与表单默认值
 *
 * @Author ByDWL
 */
import type {EnvironmentOption} from '../shared/types'

// 环境变量表单状态
export interface VariableFormState {
    envId: Id | '0'
    variableKey: string
    variableValue: string
    description: string
    isSecret: boolean
}

// 构造环境变量表单默认值
export function createVariableForm(variable?: EnvironmentVariableItem | null): VariableFormState {
    return {
        envId: variable?.envId ?? '0',
        variableKey: variable?.varKey ?? '',
        // 敏感变量后端只返回掩码，编辑时留空表示不修改
        variableValue: variable && variable.isSecret ? '' : (variable?.varValue ?? ''),
        description: variable?.description ?? '',
        isSecret: variable?.isSecret ?? false,
    }
}

// 环境变量筛选模型
export interface VariableFilterState {
    keyword: string
    envFilter: Id | 'all'
}

// 环境筛选保留“全部环境”选项，其余选项来自已加载环境
export function createVariableFilterFields(envOptions: SelectOption<Id>[]): FieldSchema<VariableFilterState>[] {
    return [
        {
            name: 'keyword',
            type: 'search',
            placeholder: '搜索变量名',
            props: {allowClear: true, style: {width: '240px'}},
        },
        {
            name: 'envFilter',
            type: 'select',
            options: [{label: '全部环境', value: FILTER_ALL_VALUE}, ...envOptions],
            props: {allowClear: false, style: {width: '190px'}},
        },
    ]
}

// 环境变量表单字段；必填标记保留原手动校验，不额外改变提示方式
export function createVariableFormFields(
    isEditing: boolean,
    envOptions: SelectOption<Id>[],
): FieldSchema<VariableFormState>[] {
    return [
        {
            name: 'envId',
            label: '所属环境',
            type: 'select',
            options: envOptions,
            disabled: isEditing,
        },
        {
            name: 'variableKey',
            label: '变量名',
            requiredMark: true,
            disabled: isEditing,
            placeholder: '例如：API_BASE_URL',
        },
        {
            name: 'variableValue',
            label: '变量值',
            type: 'password',
            requiredMark: !isEditing,
            placeholder: isEditing ? '留空表示不修改变量值' : '请输入变量值',
        },
        {
            name: 'description',
            label: '描述',
            type: 'textarea',
            props: {rows: 2},
        },
        {
            name: 'isSecret',
            type: 'checkbox',
            content: '敏感变量（列表接口脱敏显示）',
        },
    ]
}

// 环境变量表格列
export const ENV_VARIABLE_TABLE_COLUMNS: TableColumnsType<EnvironmentVariableItem> = [
    {title: '变量名', dataIndex: 'varKey', key: 'varKey', width: 200},
    {title: '变量值', dataIndex: 'varValue', key: 'varValue', width: 240},
    {title: '敏感', dataIndex: 'isSecret', key: 'isSecret', width: 80},
    {title: '所属环境', key: 'envName', width: 180},
    {title: '描述', dataIndex: 'description', key: 'description'},
    {title: '更新时间', dataIndex: 'updatedAt', key: 'updatedAt', width: 180},
    {title: '操作', key: 'action', width: 160},
]

// 构造环境变量可选环境（'0' 表示全局默认）
export function buildEnvVariableEnvOptions(environments: EnvironmentOption[]): SelectOption<Id>[] {
    return [
        {label: '全局默认', value: '0'},
        ...environments.map((environment) => ({
            label: `${environment.envName} (${environment.envCode})`,
            value: environment.id,
        })),
    ]
}
