/**
 * 质量报告常量
 * 统一维护趋势范围、导出格式与通过率判定口径
 *
 * @Author ByDWL
 */
import {COLOR_DANGER, COLOR_SUCCESS, COLOR_WARNING} from './theme'

// 报告导出格式
export const REPORT_EXPORT_FORMAT = {
    CSV: 'csv',
    EXCEL: 'excel',
} as const

export type ReportExportFormat = (typeof REPORT_EXPORT_FORMAT)[keyof typeof REPORT_EXPORT_FORMAT]

// 报告导出文件扩展名
export const REPORT_EXPORT_EXTENSION = {
    [REPORT_EXPORT_FORMAT.CSV]: 'csv',
    [REPORT_EXPORT_FORMAT.EXCEL]: 'xls',
} as const

// 趋势范围编码
export const TREND_RANGE = {
    DAYS_7: '7d',
    DAYS_30: '30d',
    DAYS_90: '90d',
    CUSTOM: 'custom',
} as const

// 各趋势范围对应的统计天数
export const TREND_RANGE_DAYS = {
    [TREND_RANGE.DAYS_7]: 7,
    [TREND_RANGE.DAYS_30]: 30,
    [TREND_RANGE.DAYS_90]: 90,
} as const

// 质量趋势默认统计天数
export const DEFAULT_TREND_DAYS = TREND_RANGE_DAYS[TREND_RANGE.DAYS_30]

// 报告概览默认展示近 7 天趋势
export const REPORT_OVERVIEW_TREND_DAYS = TREND_RANGE_DAYS[TREND_RANGE.DAYS_7]

// 通过率健康级别
export type PassRateLevel = 'healthy' | 'risk' | 'abnormal'

// 通过率阈值（单位：%）
export const PASS_RATE_THRESHOLDS: Record<PassRateLevel, number> = {
    healthy: 95,
    risk: 80,
    abnormal: 0,
}

// 通过率颜色
export const PASS_RATE_COLORS: Record<PassRateLevel, string> = {
    healthy: COLOR_SUCCESS,
    risk: COLOR_WARNING,
    abnormal: COLOR_DANGER,
}
