/**
 * 质量报告中心筛选项与下拉选项
 *
 * @Author ByDWL
 */
import {TREND_RANGE} from '@/constants/report'

// 报告时间筛选项
export const REPORT_RANGE_OPTIONS: SelectOption<ReportRange>[] = [
    {label: '近 7 天', value: TREND_RANGE.DAYS_7},
    {label: '近 30 天', value: TREND_RANGE.DAYS_30},
    {label: '自定义', value: TREND_RANGE.CUSTOM},
]

// 链路筛选选项
export const LINK_FILTER_OPTIONS: SelectOption<LinkFilter>[] = [
    {label: '全部链路', value: FILTER_ALL_VALUE},
    {label: '存在风险', value: 'risk'},
]

// 链路业务域选项
export const LINK_DOMAIN_OPTIONS: SelectOption<string>[] = [
    {label: '按业务域筛选', value: FILTER_ALL_VALUE},
    {label: '订单域', value: 'order'},
    {label: '用户域', value: 'user'},
    {label: '支付域', value: 'pay'},
]

// 变更质量时间范围选项
export const CHANGE_RANGE_OPTIONS: SelectOption<string>[] = [
    {label: '近 10 次变更', value: '10'},
    {label: '近 30 天', value: '30'},
    {label: '按版本', value: 'version'},
]

// 趋势时间筛选项
export const TREND_RANGE_OPTIONS: SelectOption<TrendRange>[] = [
    {label: '近 7 天', value: TREND_RANGE.DAYS_7},
    {label: '近 30 天', value: TREND_RANGE.DAYS_30},
    {label: '近 90 天', value: TREND_RANGE.DAYS_90},
    {label: '自定义', value: TREND_RANGE.CUSTOM},
]

// 手动标记失败原因选项
export const FAILURE_REASON_OPTIONS: SelectOption<FailureReason>[] = (['bug', 'flaky', 'env'] as FailureReason[]).map(
    (value) => ({label: FAILURE_REASON_META[value].label, value}),
)

// 缺陷严重程度选项
export const DEFECT_SEVERITY_OPTIONS: SelectOption<DefectSeverity>[] = (
    ['critical', 'major', 'minor', 'trivial'] as DefectSeverity[]
).map((value) => ({label: DEFECT_SEVERITY_META[value].label, value}))

// 缺陷解决方式选项
export const DEFECT_SOLUTION_OPTIONS: SelectOption<DefectSolution>[] = [
    {label: '✅ 已修复（代码修复）', value: 'fixed'},
    {label: '🔄 重复缺陷', value: 'duplicate'},
    {label: '❌ 不修复（设计如此）', value: 'wontfix'},
    {label: '📝 用例修复', value: 'case_fix'},
    {label: '🔧 环境修复', value: 'env_fix'},
]

// 构造解决人下拉选项
export function buildResolverOptions(names: string[]): SelectOption<string>[] {
    return names.map((name) => ({label: name, value: name}))
}
