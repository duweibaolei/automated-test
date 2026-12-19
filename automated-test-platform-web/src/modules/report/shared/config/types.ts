/**
 * 质量报告中心页面视图模型类型
 *
 * @Author ByDWL
 */

// 页内 Tab
export type ReportTab = 'report' | 'link' | 'change' | 'trend'

// 报告时间范围
export type ReportRange = '7d' | '30d' | 'custom'

// 链路筛选
export type LinkFilter = 'all' | 'risk'

// 趋势时间范围
export type TrendRange = '7d' | '30d' | '90d' | 'custom'

// 报告信息行
export interface InfoRow {
    label: string
    value: string
}

// 通过率趋势点
export interface PassRateTrendPoint {
    date: string
    passRate: number
    executed: number
}

// SLA 指标
export interface SlaIndicator {
    label: string
    value: string
    status: 'pass' | 'warn' | 'fail'
}
