/**
 * 环境管理表格与表单默认值
 *
 * @Author ByDWL
 */

import {ENABLE_STATUS} from '@/constants/status'

// 环境表单状态
export interface EnvironmentFormState {
    envCode: string
    envName: string
    baseUrl: string
    description: string
    status: EnableStatus
}

// 构造环境表单默认值
export function createEnvironmentForm(environment?: EnvironmentItem | null): EnvironmentFormState {
    return {
        envCode: environment?.envCode ?? '',
        envName: environment?.envName ?? '',
        baseUrl: environment?.baseUrl ?? '',
        description: environment?.description ?? '',
        status: environment?.status ?? ENABLE_STATUS.ENABLED,
    }
}

// 环境表单字段；状态只在编辑时显示，值通过 checkedValue 直接使用后端数字位
export const ENVIRONMENT_FORM_FIELDS: FieldSchema<EnvironmentFormState>[] = [
    {
        name: 'envCode',
        label: '环境编码',
        required: true,
        requiredMessage: '请输入环境编码',
        placeholder: 'dev / sit / uat / prod / custom',
        span: 12,
    },
    {
        name: 'envName',
        label: '环境名称',
        required: true,
        requiredMessage: '请输入环境名称',
        placeholder: '测试环境',
        span: 12,
    },
    {
        name: 'baseUrl',
        label: '基础地址',
        required: true,
        requiredMessage: '请输入 基础地址',
        placeholder: 'https://test.example.com',
    },
    {
        name: 'description',
        label: '描述',
        type: 'textarea',
        props: {rows: 2},
    },
    {
        name: 'status',
        label: '状态',
        type: 'switch',
        props: {
            checkedChildren: '启用',
            unCheckedChildren: '禁用',
            checkedValue: 1,
            unCheckedValue: 0,
        },
    },
]

// 新增时不展示状态，编辑时展示；不向表单模型增加仅用于判断的字段
export function createEnvironmentFormFields(isEditing: boolean): FieldSchema<EnvironmentFormState>[] {
    return ENVIRONMENT_FORM_FIELDS.map((field) => (field.name === 'status' ? {...field, visible: isEditing} : field))
}

// 环境筛选状态，复用列表 composable 的 keyword
export interface EnvironmentFilterState {
    keyword: string
}

// 关键词搜索沿用原输入框宽度与搜索事件
export const ENVIRONMENT_FILTER_FIELDS: FieldSchema<EnvironmentFilterState>[] = [
    {
        name: 'keyword',
        type: 'search',
        placeholder: '按环境名称搜索',
        props: {allowClear: true, style: {width: '240px'}},
    },
]

// 环境表格列
export const ENVIRONMENT_TABLE_COLUMNS: TableColumnsType<EnvironmentItem> = [
    {title: '环境编码', dataIndex: 'envCode', key: 'envCode', width: 120},
    {title: '环境名称', dataIndex: 'envName', key: 'envName', width: 160},
    {title: '基础地址', dataIndex: 'baseUrl', key: 'baseUrl'},
    {title: '描述', dataIndex: 'description', key: 'description', width: 200},
    {title: '状态', dataIndex: 'status', key: 'status', width: 90},
    {title: '更新时间', dataIndex: 'updatedAt', key: 'updatedAt', width: 180},
    {title: '操作', key: 'action', width: 200, fixed: 'right'},
]
