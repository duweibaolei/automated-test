/**
 * 质量报告中心页面交互动作
 * 职责：导出菜单分发、后端暂未实现动作的统一提示，以及缺陷编辑入口适配
 *
 * @Author ByDWL
 */
import {REPORT_EXPORT_FORMAT} from '@/constants/report'
import {EXPORT_NAME_MAP} from '../shared/config'
import type {ChangeQualityItem, DefectRecord, LinkAnalysisItem} from '../shared/report-types'

/** 页面动作依赖的报告中心能力 */
export interface ReportCenterActionsDeps {
    // 按格式导出当前报告
    exportCurrentReport: (format: REPORT_EXPORT_FORMAT) => Promise<void>
    // 导出质量趋势 CSV
    exportTrendCsv: () => void
    // 打开缺陷编辑弹窗
    openDefectEdit: (item: DefectRecord) => void
}

export function createReportCenterActions(deps: ReportCenterActionsDeps) {
    // 后端尚未提供的动作统一提示
    function notImplemented(feature: string): void {
        message.info(`${feature}后端接口未实现`)
    }

    // 导出菜单：Excel 走报告导出，CSV 走趋势导出，其余按未实现提示
    function onExport(key: string | number): void {
        if (key === REPORT_EXPORT_FORMAT.EXCEL) {
            void deps.exportCurrentReport(REPORT_EXPORT_FORMAT.EXCEL)
            return
        }
        if (key === REPORT_EXPORT_FORMAT.CSV) {
            deps.exportTrendCsv()
            return
        }
        notImplemented(`导出${EXPORT_NAME_MAP[String(key)] ?? ''}`)
    }

    // 链路、变更与趋势操作
    function compareLinkVersion(): void {
        notImplemented('链路版本对比')
    }

    function viewLinkReport(_item: LinkAnalysisItem): void {
        notImplemented('链路分析报告')
    }

    function exportLinkReport(): void {
        notImplemented('链路报告导出')
    }

    function associateChangeAnalysis(): void {
        notImplemented('关联变更分析')
    }

    function viewChangeDetail(_item: ChangeQualityItem): void {
        notImplemented('变更质量详情')
    }

    function exportChangeQuality(): void {
        notImplemented('变更质量报表导出')
    }

    function compareTrendPeriod(): void {
        notImplemented('趋势周期对比')
    }

    // 子组件编辑事件适配到缺陷编辑弹窗
    function editDefect(item: DefectRecord): void {
        deps.openDefectEdit(item)
    }

    return {
        onExport,
        compareLinkVersion,
        viewLinkReport,
        exportLinkReport,
        associateChangeAnalysis,
        viewChangeDetail,
        exportChangeQuality,
        compareTrendPeriod,
        editDefect,
    }
}
