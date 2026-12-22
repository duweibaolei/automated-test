/**
 * Agent 记忆筛选、类型与置信度展示配置
 *
 * @Author ByDWL
 */
import type {TableColumnsType} from 'ant-design-vue'
import {formatFixed, truncateText} from '@/utils/format'
import type {AgentMemory, MemoryFilterState} from './types'

// 记忆类型选项，与后端 MemoryType 对齐
export const MEMORY_TYPE_OPTIONS: SelectOption[] = [
    {label: '模式', value: 'pattern'},
    {label: '偏好', value: 'preference'},
    {label: '反馈', value: 'feedback'},
]

// 来源类型选项，与后端 AgentMemorySourceType 对齐
export const SOURCE_TYPE_OPTIONS: SelectOption[] = [
    {label: '风险分析', value: 'risk_analysis'},
    {label: '摘要', value: 'summary'},
    {label: '根因分析', value: 'root_cause'},
    {label: '用例生成', value: 'case_generation'},
    {label: '人工标记', value: 'manual_mark'},
]

// 记忆列表列
export const MEMORY_COLUMNS: TableColumnsType<AgentMemory> = [
    {title: '记忆类型', dataIndex: 'memoryType', key: 'memoryType', width: 110},
    {title: '来源类型', dataIndex: 'sourceType', key: 'sourceType', width: 120},
    {title: '模式键', dataIndex: 'patternKey', key: 'patternKey'},
    {title: '模式值', dataIndex: 'patternValue', key: 'patternValue'},
    {title: '置信度', dataIndex: 'confidence', key: 'confidence', width: 90},
    {title: '命中次数', dataIndex: 'hitCount', key: 'hitCount', width: 90},
    {title: '更新时间', dataIndex: 'updatedAt', key: 'updatedAt', width: 160},
    {title: '操作', key: 'action', width: 90},
]

// 记忆列表筛选字段；下拉变化即查询，关键词仅在搜索时查询
export const MEMORY_FILTER_FIELDS: FieldSchema<MemoryFilterState>[] = [
    {
        name: 'sourceType',
        type: 'select',
        placeholder: '来源类型',
        options: SOURCE_TYPE_OPTIONS,
        props: {style: {width: '180px'}},
    },
    {
        name: 'memoryType',
        type: 'select',
        placeholder: '记忆类型',
        options: MEMORY_TYPE_OPTIONS,
        props: {style: {width: '150px'}},
    },
    {
        name: 'keyword',
        type: 'search',
        placeholder: '搜索模式键',
        props: {allowClear: true, style: {width: '240px'}},
    },
]

// 记忆类型名称
export function memoryTypeLabel(value?: string): string {
    if (!value) {
        return '-'
    }
    return MEMORY_TYPE_OPTIONS.find((item) => item.value === value)?.label ?? value
}

// 来源类型名称
export function sourceTypeLabel(value?: string): string {
    if (!value) {
        return '-'
    }
    return SOURCE_TYPE_OPTIONS.find((item) => item.value === value)?.label ?? value
}

// 置信度展示，保留两位小数
export function formatConfidence(value?: number | null): string {
    return formatFixed(value)
}

// 模式值截断，避免表格被长 JSON 撑开
export function truncateValue(value?: string | null, maxLength = 60): string {
    return truncateText(value, maxLength)
}
