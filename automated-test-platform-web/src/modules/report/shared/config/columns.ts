/**
 * 质量报告中心表格列定义
 *
 * @Author ByDWL
 */

// 变更质量表格列
export const CHANGE_QUALITY_COLUMNS: TableColumnsType<ChangeQualityItem> = [
    {title: '变更分析', dataIndex: 'analysisName', key: 'analysisName'},
    {title: '变更代码行数', dataIndex: 'addedLines', key: 'codeLines', width: 190},
    {title: '新增缺陷数', dataIndex: 'newDefects', key: 'newDefects', width: 170},
    {title: '用例通过率', dataIndex: 'passRate', key: 'passRate', width: 130},
    {title: '覆盖用例数', dataIndex: 'cases', key: 'caseCount', width: 120},
    {title: '操作', key: 'action', width: 100},
]

// 质量趋势表格列
export const QUALITY_TREND_COLUMNS: TableColumnsType<QualityTrendPoint> = [
    {title: '日期', dataIndex: 'statDate', key: 'statDate', width: 120},
    {title: '执行用例数', dataIndex: 'executedCases', key: 'executedCases', width: 120},
    {title: '通过率', dataIndex: 'passRate', key: 'passRate', width: 110},
    {title: '新增缺陷', dataIndex: 'newDefects', key: 'newDefects', width: 100},
    {title: '自动 / 手动 / 混合', dataIndex: 'autoCases', key: 'source', width: 220},
    {title: '自动化率', key: 'automationRate', width: 110},
    {title: '备注', dataIndex: 'note', key: 'note'},
]
