/**
 * 变更质量配置
 * 职责：维护变更质量明细表格的展开行用例列定义
 *
 * @Author ByDWL
 */
import type {TableColumnsType} from 'ant-design-vue'
import type {ChangeCaseQualityItem} from '../shared/report-types'

// 用例粒度列
export const CHANGE_CASE_COLUMNS: TableColumnsType<ChangeCaseQualityItem> = [
    {title: '用例', dataIndex: 'caseNo', key: 'caseName'},
    {title: '执行次数', dataIndex: 'executionCount', key: 'executionCount', width: 100},
    {title: '通过/失败', key: 'caseResult', width: 120},
    {title: '用例通过率', dataIndex: 'passRate', key: 'casePassRate', width: 120},
    {title: '缺陷数', dataIndex: 'defectCount', key: 'caseDefects', width: 100},
]
