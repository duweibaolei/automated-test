/**
 * 字典表格、筛选、表单字段与默认值
 *
 * @Author ByDWL
 */
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'
import {ENABLE_STATUS} from '@/constants/status'

// 字典类型表单状态
export interface DictTypeFormState {
    dictType: string
    dictName: string
    status: EnableStatus
    remark: string
}

// 字典数据表单状态
export interface DictDataFormState {
    dictLabel: string
    dictValue: string
    sort: number
    status: EnableStatus
    remark: string
}

// 字典数据弹窗模型，额外承载仅用于禁用展示的所属类型名称
export interface DictDataFormModel extends DictDataFormState {
    typeName: string
}

// 构造字典类型表单默认值
export function createDictTypeForm(type?: DictTypeItem | null): DictTypeFormState {
    return {
        dictType: type?.dictType ?? '',
        dictName: type?.dictName ?? '',
        status: type?.status ?? ENABLE_STATUS.ENABLED,
        remark: type?.remark ?? '',
    }
}

// 构造字典数据表单默认值
export function createDictDataForm(): DictDataFormState {
    return {dictLabel: '', dictValue: '', sort: 1, status: NUMERIC_FLAG_TRUE, remark: ''}
}

// 字典数据表格列
export const DICT_DATA_TABLE_COLUMNS: TableColumnsType<DictDataItem> = [
    {title: '字典标签', dataIndex: 'dictLabel', key: 'dictLabel'},
    {title: '字典值', dataIndex: 'dictValue', key: 'dictValue'},
    {title: '排序', dataIndex: 'sort', key: 'sort', width: 80},
    {title: '状态', dataIndex: 'status', key: 'status', width: 90},
    {title: '备注', dataIndex: 'remark', key: 'remark'},
    {title: '操作', key: 'action', width: 100},
]

// 字典类型筛选状态，保留 typeKeyword 作为既有查询状态引用
export interface DictTypeFilterState {
    typeKeyword: string
}

// 字典名称搜索沿用原输入框宽度与搜索事件
export const DICT_TYPE_FILTER_FIELDS: FieldSchema<DictTypeFilterState>[] = [
    {
        name: 'typeKeyword',
        type: 'search',
        placeholder: '按字典名称搜索',
        props: {allowClear: true, style: {width: '240px'}},
    },
]

// 字典类型表单字段；状态直接使用后端数字位
export const DICT_TYPE_FORM_FIELDS: FieldSchema<DictTypeFormState>[] = [
    {
        name: 'dictType',
        label: '字典类型编码',
        requiredMark: true,
        placeholder: '例如：trigger_source',
    },
    {
        name: 'dictName',
        label: '字典类型名称',
        requiredMark: true,
        placeholder: '例如：触发来源',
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
    {
        name: 'remark',
        label: '备注',
        type: 'textarea',
        props: {rows: 2},
    },
]

// 字典数据表单字段；标签、值、排序与状态各占半行，所属类型仅作禁用展示
export const DICT_DATA_FORM_FIELDS: FieldSchema<DictDataFormModel>[] = [
    {name: 'typeName', label: '所属字典类型', disabled: true},
    {
        name: 'dictLabel',
        label: '字典标签',
        requiredMark: true,
        placeholder: '例如：手动触发',
        span: 12,
    },
    {
        name: 'dictValue',
        label: '字典值',
        requiredMark: true,
        placeholder: '例如：manual',
        span: 12,
    },
    {
        name: 'sort',
        label: '排序',
        type: 'number',
        span: 12,
        props: {min: 0, max: 9999, style: {width: '100%'}},
    },
    {
        name: 'status',
        label: '状态',
        type: 'switch',
        span: 12,
        props: {
            checkedChildren: '启用',
            unCheckedChildren: '禁用',
            checkedValue: 1,
            unCheckedValue: 0,
        },
    },
    {
        name: 'remark',
        label: '备注',
        type: 'textarea',
        props: {rows: 2},
    },
]
