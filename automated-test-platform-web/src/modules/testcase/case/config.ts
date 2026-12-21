/**
 * 测试用例局部筛选、表单、表格与导入配置
 *
 * @Author ByDWL
 */
import {CASE_IMPORT_FORMAT, CASE_SOURCE} from '@/constants/testcase'
import {CASE_STATUS, SCOPE_TYPE} from '@/constants/status'
import type {ScopeType} from '../../../types/common'
import type {
    CaseImportFormat,
    CasePriority,
    CaseScopePayload,
    CaseScopeRelation,
    CaseSource,
    CaseStatus,
    CaseStep,
    PageElement,
    TestCase,
    TestCaseDetail,
    TestCaseImportRow,
} from '../shared/types'
import type {AiCaseGenerateFormState, AiCaseMergeFormState, CaseFormState} from './types'

// 用例列表表格列
export const TEST_CASE_COLUMNS: TableColumnsType<TestCase> = [
    {title: '用例ID', dataIndex: 'caseNo', key: 'caseNo', width: 110},
    {title: '用例名称', dataIndex: 'caseName', key: 'caseName'},
    {title: '来源', dataIndex: 'source', key: 'source', width: 100},
    {title: '所属模块', dataIndex: 'moduleName', key: 'moduleName', width: 110},
    {title: '优先级', dataIndex: 'priority', key: 'priority', width: 90},
    {title: '健康度', dataIndex: 'healthScore', key: 'healthScore', width: 110},
    {title: '标签 / 链路', key: 'bindings', width: 200},
    {title: '状态', key: 'status', width: 150},
    {title: '操作', key: 'action', width: 150},
]

// 用例覆盖范围表格列
export const CASE_SCOPE_COLUMNS: TableColumnsType<CaseScopeRelation> = [
    {title: '范围类型', dataIndex: 'scopeType', key: 'scopeType', width: 140},
    {title: '路径模式', dataIndex: 'scopePathPattern', key: 'scopePathPattern'},
]

// 用例状态选项
export const CASE_STATUS_OPTIONS: SelectOption<CaseStatus>[] = [
    {label: '草稿', value: CASE_STATUS.DRAFT},
    {label: '正常', value: CASE_STATUS.ACTIVE},
    {label: '不稳定', value: CASE_STATUS.UNSTABLE},
    {label: '失效', value: CASE_STATUS.DISABLED},
]

// 覆盖范围类型选项
export const SCOPE_TYPE_OPTIONS: SelectOption<ScopeType>[] = [
    {label: '前端页面', value: SCOPE_TYPE.FRONTEND_PAGE},
    {label: '前端组件', value: SCOPE_TYPE.FRONTEND_COMPONENT},
    {label: '后端接口', value: SCOPE_TYPE.BACKEND_API},
    {label: '后端服务', value: SCOPE_TYPE.BACKEND_SERVICE},
    {label: '数据库表', value: SCOPE_TYPE.DATABASE_TABLE},
]

// 新增一条空白覆盖范围
export function createScopeRow(): CaseScopePayload {
    return {scopeType: SCOPE_TYPE.BACKEND_SERVICE, scopePathPattern: ''}
}

// 用例详情元素表格列
export const CASE_DETAIL_ELEMENT_COLUMNS: TableColumnsType<PageElement> = [
    {title: '元素编码', dataIndex: 'elementCode', key: 'elementCode'},
    {title: '所属页面', dataIndex: 'pageName', key: 'pageName', width: 140},
    {title: '状态', dataIndex: 'status', key: 'status', width: 100},
]

// 健康度进度条状态
export function healthStatus(score: number): 'success' | 'normal' | 'exception' {
    if (score >= HEALTH_SCORE_EXCELLENT) {
        return HEALTH_LEVEL.SUCCESS
    }
    return score >= HEALTH_SCORE_PASS ? HEALTH_LEVEL.NORMAL : HEALTH_LEVEL.EXCEPTION
}

// 健康度进度条颜色
export function healthColor(score: number): string {
    if (score >= HEALTH_SCORE_EXCELLENT) {
        return HEALTH_COLOR_EXCELLENT
    }
    return score >= HEALTH_SCORE_PASS ? COLOR_WARNING : HEALTH_COLOR_DANGER
}

// 用例来源选项
export const CASE_SOURCE_OPTIONS: SelectOption<CaseSource>[] = [
    {label: '手动录入', value: CASE_SOURCE.MANUAL},
    {label: 'AI 生成', value: CASE_SOURCE.AUTO},
    {label: '混合', value: CASE_SOURCE.HYBRID},
    {label: '外部导入', value: CASE_SOURCE.IMPORTED},
]

// 用例优先级选项（保持原型 P2→P0 顺序）
export const CASE_PRIORITY_OPTIONS: SelectOption<CasePriority>[] = [
    {label: 'P2', value: 'P2'},
    {label: 'P1', value: 'P1'},
    {label: 'P0', value: 'P0'},
]

// AI 生成表单；预览、草稿确认与落库仍由弹窗流程控制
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

// AI 合并弹窗顶部基础字段；步骤保留与采用仍使用专用勾选区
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

// 新增用例默认值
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

// 用例列表筛选模型，字段变更仍通过组件原有 v-model 事件上报
export interface CaseListFilterState {
    keyword: string
    automationStatus: string
}

// 自动化状态选项保持状态元数据的原始顺序
export const CASE_AUTOMATION_STATUS_OPTIONS: SelectOption<string>[] = Object.entries(AUTOMATION_STATUS_META).map(
    ([value, meta]) => ({value, label: meta.label}),
)

// 关键词沿用普通输入框与实时 watch 查询，自动化状态保留原宽度与可清空行为
export const CASE_LIST_FILTER_FIELDS: FieldSchema<CaseListFilterState>[] = [
    {
        name: 'automationStatus',
        type: 'select',
        placeholder: '自动化状态',
        options: CASE_AUTOMATION_STATUS_OPTIONS,
        props: {
            allowClear: true,
            style: {width: '150px'},
        },
    },
    {
        name: 'keyword',
        type: 'search',
        placeholder: '搜索用例编号或名称',
        props: {style: {width: '220px'}},
    },
]

// 用例详情只读字段；健康度通过同名插槽展示进度条，其余空值由统一展示组件处理
export const CASE_DETAIL_DESCRIPTION_FIELDS: FieldSchema<TestCaseDetail>[] = [
    {name: 'moduleName', label: '所属模块', emptyText: '-'},
    {name: 'healthScore', label: '健康度'},
    {name: 'preCondition', label: '前置条件', span: 2, emptyText: '-'},
    {name: 'description', label: '用例描述', span: 2, emptyText: '-'},
    {name: 'createdAt', label: '创建时间', emptyText: '-'},
    {name: 'updatedAt', label: '更新时间', emptyText: '-'},
]

// 用例步骤表格列，元素、动作与断言由步骤面板的单元格渲染映射定制
export const CASE_STEP_COLUMNS: TableColumnsType<CaseStep> = [
    {title: '序号', dataIndex: 'stepOrder', key: 'stepOrder', width: 64},
    {title: '操作元素', key: 'element', width: 140},
    {title: '动作', key: 'action', width: 96},
    {title: '输入值', dataIndex: 'actionValue', key: 'actionValue'},
    {title: '断言', key: 'assert', width: 180},
    {title: '描述', dataIndex: 'description', key: 'description'},
]

// 构造新建与编辑用例字段；必填星号仅保留原视觉标记，不新增校验规则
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

// 外部用例导入表单；模板操作仅占用布局字段，不参与导入请求
export interface ImportCaseFormState {
    format: CaseImportFormat
    templateAction: string
    file: File | null
}

// 构造导入表单默认值
export function createImportCaseForm(): ImportCaseFormState {
    return {
        format: CASE_IMPORT_FORMAT.CSV,
        templateAction: '',
        file: null,
    }
}

// 导入格式选项
export const IMPORT_FORMAT_OPTIONS: SelectOption<CaseImportFormat>[] = [
    {label: 'CSV', value: CASE_IMPORT_FORMAT.CSV},
    {label: 'JSON', value: CASE_IMPORT_FORMAT.JSON},
]

// 格式与文件使用标准字段，模板下载和文件选择保留原插槽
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

// 导入预览表格列保持原顺序与宽度
export const IMPORT_ROW_COLUMNS: TableColumnsType<TestCaseImportRow> = [
    {title: '行号', dataIndex: 'rowNo', key: 'rowNo', width: 70},
    {title: '用例名', dataIndex: 'caseName', key: 'caseName'},
    {title: '模块', dataIndex: 'moduleName', key: 'moduleName', width: 140},
    {title: '状态', key: 'status', width: 110},
    {title: '错误信息', key: 'errors'},
]
