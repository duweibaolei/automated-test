/**
 * 质量报告中心导出菜单
 *
 * @Author ByDWL
 */
import {REPORT_EXPORT_FORMAT} from '@/constants/report'

// 导出菜单
export const EXPORT_MENU: MenuProps['items'] = [
    {key: REPORT_EXPORT_FORMAT.EXCEL, label: '导出测试报告 (Excel)'},
    {key: REPORT_EXPORT_FORMAT.CSV, label: '导出趋势数据 (CSV)'},
]

// 导出任务名称映射
export const EXPORT_NAME_MAP: Record<string, string> = {
    [REPORT_EXPORT_FORMAT.EXCEL]: '测试报告 (Excel)',
    [REPORT_EXPORT_FORMAT.CSV]: '趋势数据 (CSV)',
}
