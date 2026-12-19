/**
 * 业务链路表单字段与默认值配置。
 *
 * @Author ByDWL
 */
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'
import {CASE_SOURCE} from '@/constants/testcase'
import type {EnableStatus} from '../../../types/common'
import {ENABLE_STATUS_OPTIONS} from '../shared/config'

// 业务链路表单（新建/编辑共用）
export interface LinkFormState {
    linkName: string
    description: string
    source: 'manual' | 'auto'
    status: EnableStatus
}

// 新增业务链路默认值
export function createLinkForm(): LinkFormState {
    return {
        linkName: '',
        description: '',
        source: CASE_SOURCE.MANUAL,
        status: NUMERIC_FLAG_TRUE,
    }
}

// 重建依赖图只需输入变更分析 ID
export interface LinkRebuildFormState {
    analysisId?: Id
}

export const LINK_REBUILD_FORM_FIELDS: FieldSchema<LinkRebuildFormState>[] = [
    {
        name: 'analysisId',
        placeholder: '请输入完整的变更分析 ID',
        props: {allowClear: true, style: {width: '100%'}},
    },
]

// 链路来源选项保持原有文案和顺序。
export const LINK_SOURCE_OPTIONS: SelectOption<LinkFormState['source']>[] = [
    {label: '手动编排', value: CASE_SOURCE.MANUAL},
    {label: 'AI 识别', value: CASE_SOURCE.AUTO},
]

// 构造链路表单字段，状态仅在编辑时展示。
export function createLinkFormFields(isEditing: boolean): FieldSchema<LinkFormState>[] {
    return [
        {
            name: 'linkName',
            label: '链路名称',
            requiredMark: true,
            placeholder: '请输入链路名称',
        },
        {
            name: 'description',
            label: '链路描述',
            type: 'textarea',
            placeholder: '描述业务链路的关键节点',
            props: {rows: 3},
        },
        {
            name: 'source',
            label: '来源',
            type: 'radio',
            options: LINK_SOURCE_OPTIONS,
        },
        {
            name: 'status',
            label: '状态',
            type: 'select',
            visible: isEditing,
            options: ENABLE_STATUS_OPTIONS,
            props: {allowClear: false},
        },
    ]
}
