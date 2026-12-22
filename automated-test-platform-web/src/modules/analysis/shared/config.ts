/**
 * 分析域公共配置：风险、受影响用例与领域展示转换
 *
 * @Author ByDWL
 */
import {formatDateTime, formatPlainNumber, formatText} from '@/utils/format'

// 风险等级选项（显式顺序 high → medium → low）
export const RISK_LEVEL_OPTIONS: SelectOption<RiskLevel>[] = (['high', 'medium', 'low'] as RiskLevel[]).map(
    (value) => ({label: RISK_LEVEL_META[value].label, value}),
)

// 风险等级筛选项
export const RISK_LEVEL_FILTER_OPTIONS: SelectOption<'all' | RiskLevel>[] = [
    {label: '全部等级', value: FILTER_ALL_VALUE},
    ...RISK_LEVEL_OPTIONS,
]

// 影响类型筛选项
export const AFFECTED_TYPE_FILTER_OPTIONS: SelectOption<'all' | AffectedType>[] = [
    {label: '全部影响类型', value: FILTER_ALL_VALUE},
    ...(['added', 'modified', 'deleted', 'risk_affected'] as AffectedType[]).map((value) => ({
        label: AFFECTED_TYPE_META[value].label,
        value,
    })),
]

// 处理状态筛选项
export const HANDLING_STATUS_FILTER_OPTIONS: SelectOption<'all' | HandlingStatus>[] = [
    {label: '全部处理状态', value: FILTER_ALL_VALUE},
    ...(['pending', 'tested', 'bypassed'] as HandlingStatus[]).map((value) => ({
        label: HANDLING_STATUS_META[value].label,
        value,
    })),
]

// 受影响用例表格列
export const AFFECTED_CASE_COLUMNS: TableColumnsType<AffectedCase> = [
    {title: '用例编号', dataIndex: 'caseNo', key: 'caseNo', width: 130},
    {title: '用例名称', dataIndex: 'caseName', key: 'caseName'},
    {title: '模块', dataIndex: 'moduleName', key: 'moduleName', width: 110},
    {title: '优先级', dataIndex: 'priority', key: 'priority', width: 80},
    {title: '用例状态', dataIndex: 'caseStatus', key: 'caseStatus', width: 100},
    {title: '影响类型', dataIndex: 'affectedType', key: 'affectedType', width: 110},
    {title: '处理状态', dataIndex: 'handlingStatus', key: 'handlingStatus', width: 100},
    {title: '自动化状态', dataIndex: 'automationStatus', key: 'automationStatus', width: 110},
    {title: '推荐动作', dataIndex: 'recommendedAction', key: 'recommendedAction', width: 130},
]

// 风险等级筛选转后端参数
export function riskLevelParam(filter: 'all' | RiskLevel): RiskLevel | undefined {
    return filter === FILTER_ALL_VALUE ? undefined : filter
}

// 影响类型筛选转后端参数
export function affectedTypeParam(filter: 'all' | AffectedType): AffectedType | undefined {
    return filter === FILTER_ALL_VALUE ? undefined : filter
}

// 处理状态筛选转后端参数
export function handlingStatusParam(filter: 'all' | HandlingStatus): HandlingStatus | undefined {
    return filter === FILTER_ALL_VALUE ? undefined : filter
}

// 风险三值视图模型
export interface RiskLevelTriple {
    // AI 等级
    ai?: RiskLevel
    // 人工等级
    manual?: RiskLevel
    // 生效等级
    effective?: RiskLevel
}

/**
 * 提取 AI、人工与生效三个风险等级
 *
 * 生效等级优先取后端计算结果，缺失时按「人工优先、AI 兜底」推导
 *
 * @param source 分析或风险评估
 * @return 三值视图模型
 */
export function riskLevelTriple(source: {
    riskLevel?: RiskLevel | null
    riskLevelManual?: RiskLevel | null
    effectiveRiskLevel?: RiskLevel | null
}): RiskLevelTriple {
    const ai = source.riskLevel ?? undefined
    const manual = source.riskLevelManual ?? undefined
    const effective = source.effectiveRiskLevel ?? manual ?? ai
    return {ai, manual, effective}
}

// 变更规模文案，支持 NULL
export function formatSizeParts(
    additions?: number | null,
    deletions?: number | null,
    changedFiles?: number | null,
): string {
    if (additions == null && deletions == null && changedFiles == null) {
        return '未知'
    }
    const additionsText = additions == null ? '未知' : `+${additions}`
    const deletionsText = deletions == null ? '未知' : `-${deletions}`
    const lines = `${additionsText} / ${deletionsText}`
    return changedFiles == null ? lines : `${lines} · ${changedFiles} 个文件`
}

// 计数展示，NULL 显示「未知」
export function formatCount(value?: number | null): string {
    return formatPlainNumber(value, '未知')
}

// 分数展示，NULL 显示「未知」
export function formatScore(value?: number | null): string {
    return formatPlainNumber(value, '未知')
}

// 风险因素贡献分展示
export function formatFactorScore(value?: number | null): string {
    return value == null ? '未知' : `+${value}`
}

// 文本展示，NULL 或空串显示「未知」
export function formatNullableText(value?: string | null): string {
    return formatText(value, '未知')
}

// 时间展示，NULL 显示「未知」
export function formatDateTimeOrUnknown(value?: string | null): string {
    return formatDateTime(value, '未知')
}
