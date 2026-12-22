/**
 * 用例列表、筛选、详情与基础选项配置。
 *
 * @Author ByDWL
 */
import {CASE_SOURCE} from '@/constants/testcase'
import {CASE_STATUS, SCOPE_TYPE} from '@/constants/status'
import type {ScopeType} from '@/types/common'
import type {
    CasePriority,
    CaseScopePayload,
    CaseScopeRelation,
    CaseSource,
    CaseStatus,
    PageElement,
    TestCase,
    TestCaseDetail,
} from '../../shared/types'

/** 用例列表表格列 */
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

/** 用例覆盖范围表格列 */
export const CASE_SCOPE_COLUMNS: TableColumnsType<CaseScopeRelation> = [
    {title: '范围类型', dataIndex: 'scopeType', key: 'scopeType', width: 140},
    {title: '路径模式', dataIndex: 'scopePathPattern', key: 'scopePathPattern'},
]

/** 用例状态选项（按草稿、正常、不稳定、失效顺序从状态元数据派生） */
export const CASE_STATUS_OPTIONS: SelectOption<CaseStatus>[] = (
    [CASE_STATUS.DRAFT, CASE_STATUS.ACTIVE, CASE_STATUS.UNSTABLE, CASE_STATUS.DISABLED] as CaseStatus[]
).map((value) => ({label: CASE_STATUS_META[value].label, value}))

/** 覆盖范围类型选项（按展示顺序从范围类型元数据派生） */
export const SCOPE_TYPE_OPTIONS: SelectOption<ScopeType>[] = (
    [
        SCOPE_TYPE.FRONTEND_PAGE,
        SCOPE_TYPE.FRONTEND_COMPONENT,
        SCOPE_TYPE.BACKEND_API,
        SCOPE_TYPE.BACKEND_SERVICE,
        SCOPE_TYPE.DATABASE_TABLE,
    ] as ScopeType[]
).map((value) => ({label: SCOPE_TYPE_META[value].label, value}))

/** 新增一条空白覆盖范围 */
export function createScopeRow(): CaseScopePayload {
    return {scopeType: SCOPE_TYPE.BACKEND_SERVICE, scopePathPattern: ''}
}

/** 用例详情元素表格列 */
export const CASE_DETAIL_ELEMENT_COLUMNS: TableColumnsType<PageElement> = [
    {title: '元素编码', dataIndex: 'elementCode', key: 'elementCode'},
    {title: '所属页面', dataIndex: 'pageName', key: 'pageName', width: 140},
    {title: '状态', dataIndex: 'status', key: 'status', width: 100},
]

/** 健康度进度条状态 */
export function healthStatus(score: number): 'success' | 'normal' | 'exception' {
    if (score >= HEALTH_SCORE_EXCELLENT) {
        return HEALTH_LEVEL.SUCCESS
    }
    return score >= HEALTH_SCORE_PASS ? HEALTH_LEVEL.NORMAL : HEALTH_LEVEL.EXCEPTION
}

/** 健康度进度条颜色 */
export function healthColor(score: number): string {
    if (score >= HEALTH_SCORE_EXCELLENT) {
        return HEALTH_COLOR_EXCELLENT
    }
    return score >= HEALTH_SCORE_PASS ? COLOR_WARNING : HEALTH_COLOR_DANGER
}

/** 用例来源选项（按手动录入、AI 生成、混合、外部导入顺序从来源元数据派生） */
export const CASE_SOURCE_OPTIONS: SelectOption<CaseSource>[] = (
    [CASE_SOURCE.MANUAL, CASE_SOURCE.AUTO, CASE_SOURCE.HYBRID, CASE_SOURCE.IMPORTED] as CaseSource[]
).map((value) => ({label: CASE_SOURCE_META[value].label, value}))

/** 用例优先级选项（保持原型 P2→P0 顺序，从优先级元数据派生） */
export const CASE_PRIORITY_OPTIONS: SelectOption<CasePriority>[] = (['P2', 'P1', 'P0'] as CasePriority[]).map(
    (value) => ({label: CASE_PRIORITY_META[value].label, value}),
)

/** 用例列表筛选模型，字段变更仍通过组件原有 v-model 事件上报 */
export interface CaseListFilterState {
    keyword: string
    automationStatus: string
}

/** 自动化状态选项保持状态元数据的原始顺序 */
export const CASE_AUTOMATION_STATUS_OPTIONS: SelectOption<string>[] = Object.entries(AUTOMATION_STATUS_META).map(
    ([value, meta]) => ({value, label: meta.label}),
)

/** 关键词沿用普通输入框与实时 watch 查询，自动化状态保留原宽度与可清空行为 */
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

/** 用例详情只读字段；健康度通过同名插槽展示进度条，其余空值由统一展示组件处理 */
export const CASE_DETAIL_DESCRIPTION_FIELDS: FieldSchema<TestCaseDetail>[] = [
    {name: 'moduleName', label: '所属模块', emptyText: '-'},
    {name: 'healthScore', label: '健康度'},
    {name: 'preCondition', label: '前置条件', span: 2, emptyText: '-'},
    {name: 'description', label: '用例描述', span: 2, emptyText: '-'},
    {name: 'createdAt', label: '创建时间', emptyText: '-'},
    {name: 'updatedAt', label: '更新时间', emptyText: '-'},
]
