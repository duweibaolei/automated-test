/**
 * 标签表单、表格与选项配置。
 *
 * @Author ByDWL
 */
import type {CaseTag} from '../shared/types'

// 标签表单（新建/编辑共用）
export interface TagFormState {
    tagName: string
    tagColor: string
}

// 新增标签默认值
export function createTagForm(): TagFormState {
    return {
        tagName: '',
        tagColor: '蓝',
    }
}

// 标签表格列
export const TAG_COLUMNS: TableColumnsType<CaseTag> = [
    {title: '标签名称', dataIndex: 'tagName', key: 'tagName'},
    {title: '颜色', dataIndex: 'tagColor', key: 'tagColor', width: 120},
    {title: '绑定用例数', dataIndex: 'boundCaseCount', key: 'boundCaseCount', width: 140},
    {title: '创建时间', dataIndex: 'createdAt', key: 'createdAt', width: 160},
    {title: '操作', key: 'action', width: 140},
]

// 标签颜色选项
export const TAG_COLOR_OPTIONS: SelectOption<string>[] = [
    {label: '蓝', value: '蓝'},
    {label: '绿', value: '绿'},
    {label: '橙', value: '橙'},
    {label: '红', value: '红'},
    {label: '紫', value: '紫'},
]

// 批量绑定模型，仅用于弹窗内选择，提交时复制 ID 数组
export interface BatchBindTagFormState {
    caseIds: Id[]
    tagIds: Id[]
}

// 用例与标签选项由页面根据当前页数据和全部标签注入
export function createBatchBindTagFields(
    caseOptions: SelectOption<Id>[],
    tagOptions: SelectOption<Id>[],
): FieldSchema<BatchBindTagFormState>[] {
    return [
        {
            name: 'caseIds',
            label: '选择用例',
            type: 'select',
            requiredMark: true,
            placeholder: '请选择要绑定标签的用例',
            options: caseOptions,
            props: {
                mode: 'multiple',
                showSearch: true,
                optionFilterProp: 'label',
                allowClear: false,
            },
        },
        {
            name: 'tagIds',
            label: '选择标签',
            type: 'select',
            requiredMark: true,
            placeholder: '请选择要追加的标签',
            options: tagOptions,
            props: {
                mode: 'multiple',
                showSearch: true,
                optionFilterProp: 'label',
                allowClear: false,
            },
        },
    ]
}

// 标签名称与颜色沿用原弹窗的控件、占位提示及选项顺序。
export const TAG_FORM_FIELDS: FieldSchema<TagFormState>[] = [
    {
        name: 'tagName',
        label: '标签名称',
        requiredMark: true,
        placeholder: '请输入标签名称',
    },
    {
        name: 'tagColor',
        label: '标签颜色',
        type: 'radio',
        options: TAG_COLOR_OPTIONS,
    },
]
