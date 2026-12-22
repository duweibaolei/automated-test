/**
 * 用例新增编辑、AI 生成合并与导入表单配置。
 *
 * @Author ByDWL
 */
import {CASE_IMPORT_FORMAT, CASE_SOURCE} from '@/constants/testcase'
import {CASE_STATUS} from '@/constants/status'
import type {CaseImportFormat, TestCaseImportRow} from '../../shared/types'
import type {AiCaseGenerateFormState, AiCaseMergeFormState, CaseFormState} from '../types'
import {CASE_PRIORITY_OPTIONS, CASE_SOURCE_OPTIONS, CASE_STATUS_OPTIONS, SCOPE_TYPE_OPTIONS} from './case-list-config'

/** AI 生成表单；预览、草稿确认与落库仍由弹窗流程控制 */
export const AI_CASE_GENERATE_FORM_FIELDS: FieldSchema<AiCaseGenerateFormState>[] = [
    {
        name: 'pageUrl',
        label: '页面地址',
        requiredMark: true,
        placeholder: 'https://example.com/login',
        span: 12,
    },
    {
        name: 'moduleName',
        label: '归属模块',
        requiredMark: true,
        placeholder: '如：用户中心',
        span: 12,
    },
    {
        name: 'pageDescription',
        label: '页面描述',
        type: 'textarea',
        requiredMark: true,
        props: {rows: 3, placeholder: '描述页面结构、关键交互与预期行为'},
    },
    {
        name: 'requirement',
        label: '需求描述',
        type: 'textarea',
        props: {rows: 2, placeholder: '可选'},
    },
    {
        name: 'maxCases',
        label: '生成数量',
        type: 'number',
        span: 8,
        props: {min: 1, max: 10, style: {width: '100%'}},
    },
    {
        name: 'scopeType',
        label: '覆盖范围类型（可选）',
        type: 'select',
        options: SCOPE_TYPE_OPTIONS,
        placeholder: '不设置',
        span: 8,
    },
    {
        name: 'scopePath',
        label: '覆盖范围路径（可选）',
        placeholder: 'src/service/*',
        span: 8,
    },
]

/** AI 合并弹窗顶部基础字段；步骤保留与采用仍使用专用勾选区 */
export const AI_CASE_MERGE_FORM_FIELDS: FieldSchema<AiCaseMergeFormState>[] = [
    {name: 'caseName', label: '用例名称', requiredMark: true, span: 12},
    {
        name: 'priority',
        label: '优先级',
        type: 'select',
        options: CASE_PRIORITY_OPTIONS,
        span: 12,
    },
    {name: 'preCondition', label: '前置条件', type: 'textarea', props: {rows: 2}},
    {name: 'description', label: '用例描述', type: 'textarea', props: {rows: 2}},
]

/** 新增用例默认值 */
export function createCaseForm(): CaseFormState {
    return {
        caseName: '',
        moduleName: undefined,
        source: CASE_SOURCE.MANUAL,
        priority: 'P2',
        status: CASE_STATUS.DRAFT,
        preCondition: '',
        description: '',
        scopes: [],
    }
}

/** 构造新建与编辑用例字段；必填星号仅保留原视觉标记，不新增校验规则 */
export function createCaseFormFields(mode: 'create' | 'edit'): FieldSchema<CaseFormState>[] {
    return [
        {
            name: 'caseName',
            label: '用例名称',
            requiredMark: true,
            placeholder: '请输入用例名称',
        },
        {
            name: 'moduleName',
            label: '所属模块',
            placeholder: '如：用户管理',
            span: 12,
        },
        {
            name: 'source',
            label: '来源',
            requiredMark: true,
            options: CASE_SOURCE_OPTIONS,
            span: 12,
            props: {allowClear: false},
        },
        {
            name: 'priority',
            label: '优先级',
            type: 'radio',
            options: CASE_PRIORITY_OPTIONS,
            span: 12,
            props: {
                buttonStyle: 'solid',
                optionType: 'button',
            },
        },
        {
            name: 'status',
            label: '状态',
            options: CASE_STATUS_OPTIONS,
            span: 12,
            visible: mode === 'edit',
            props: {allowClear: false},
        },
        {
            name: 'preCondition',
            label: '前置条件',
            type: 'textarea',
            placeholder: '用例执行前置条件',
            props: {rows: 2},
        },
        {
            name: 'description',
            label: '用例描述',
            type: 'textarea',
            placeholder: '用例描述',
            props: {rows: 3},
        },
        {
            name: 'scopes',
            label: '覆盖范围（用于变更分析圈选）',
            type: 'slot',
        },
    ]
}

/** 外部用例导入表单；模板操作仅占用布局字段，不参与导入请求 */
export interface ImportCaseFormState {
    format: CaseImportFormat
    templateAction: string
    file: File | null
}

/** 构造导入表单默认值 */
export function createImportCaseForm(): ImportCaseFormState {
    return {
        format: CASE_IMPORT_FORMAT.CSV,
        templateAction: '',
        file: null,
    }
}

/** 导入格式选项 */
export const IMPORT_FORMAT_OPTIONS: SelectOption<CaseImportFormat>[] = [
    {label: 'CSV', value: CASE_IMPORT_FORMAT.CSV},
    {label: 'JSON', value: CASE_IMPORT_FORMAT.JSON},
]

/** 格式与文件使用标准字段，模板下载和文件选择保留原插槽 */
export const IMPORT_CASE_FORM_FIELDS: FieldSchema<ImportCaseFormState>[] = [
    {
        name: 'format',
        label: '文件格式',
        type: 'radio',
        options: IMPORT_FORMAT_OPTIONS,
        span: 10,
        props: {
            buttonStyle: 'solid',
            optionType: 'button',
        },
    },
    {
        name: 'templateAction',
        label: '模板',
        type: 'slot',
        span: 14,
    },
    {
        name: 'file',
        label: '导入文件',
        type: 'slot',
        requiredMark: true,
    },
]

/** 导入预览表格列保持原顺序与宽度 */
export const IMPORT_ROW_COLUMNS: TableColumnsType<TestCaseImportRow> = [
    {title: '行号', dataIndex: 'rowNo', key: 'rowNo', width: 70},
    {title: '用例名', dataIndex: 'caseName', key: 'caseName'},
    {title: '模块', dataIndex: 'moduleName', key: 'moduleName', width: 140},
    {title: '状态', key: 'status', width: 110},
    {title: '错误信息', key: 'errors'},
]
