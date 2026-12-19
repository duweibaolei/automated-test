/**
 * 测试数据集表单、表格与选项配置。
 *
 * @Author ByDWL
 */
import {CASE_SOURCE} from '@/constants/testcase'
import type {TestDataSet} from '../shared/types'

// 数据集表单（新建/编辑共用）
export interface DataSetFormState {
    setName: string
    description: string
    dataJson: string
    source: 'auto' | 'manual'
}

// 新增数据集默认值
export function createDataSetForm(): DataSetFormState {
    return {
        setName: '',
        description: '',
        dataJson: '{}',
        source: CASE_SOURCE.MANUAL,
    }
}

// 数据集表格列
export const DATA_SET_COLUMNS: TableColumnsType<TestDataSet> = [
    {title: '数据集名称', dataIndex: 'setName', key: 'setName', width: 200},
    {title: '来源', dataIndex: 'source', key: 'source', width: 110},
    {title: '数据预览', key: 'preview'},
    {title: '创建人', dataIndex: 'createdBy', key: 'createdBy', width: 140},
    {title: '更新时间', dataIndex: 'updatedAt', key: 'updatedAt', width: 140},
    {title: '操作', key: 'action', width: 120},
]

// 数据来源选项保持原有文案和顺序。
export const DATA_SET_SOURCE_OPTIONS: SelectOption<DataSetFormState['source']>[] = [
    {label: '手动录入', value: CASE_SOURCE.MANUAL},
    {label: 'AI 生成', value: CASE_SOURCE.AUTO},
]

// 数据集名称、描述、JSON 内容与来源沿用原弹窗配置。
export const DATA_SET_FORM_FIELDS: FieldSchema<DataSetFormState>[] = [
    {
        name: 'setName',
        label: '数据集名称',
        requiredMark: true,
        placeholder: '请输入数据集名称',
    },
    {
        name: 'description',
        label: '数据集描述',
        type: 'textarea',
        placeholder: '描述数据集的使用场景',
        props: {rows: 2},
    },
    {
        name: 'dataJson',
        label: '数据内容 (JSON 对象)',
        type: 'textarea',
        requiredMark: true,
        placeholder: '{ "username": "admin@test.com" }',
        props: {rows: 6, class: 'mono'},
    },
    {
        name: 'source',
        label: '来源',
        type: 'radio',
        options: DATA_SET_SOURCE_OPTIONS,
    },
]
