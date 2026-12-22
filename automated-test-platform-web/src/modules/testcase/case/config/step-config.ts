/**
 * 用例步骤表格配置。
 *
 * @Author ByDWL
 */
import type {CaseStep} from '../../shared/types'

/** 用例步骤表格列，元素、动作与断言由步骤面板的单元格渲染映射定制 */
export const CASE_STEP_COLUMNS: TableColumnsType<CaseStep> = [
    {title: '序号', dataIndex: 'stepOrder', key: 'stepOrder', width: 64},
    {title: '操作元素', key: 'element', width: 140},
    {title: '动作', key: 'action', width: 96},
    {title: '输入值', dataIndex: 'actionValue', key: 'actionValue'},
    {title: '断言', key: 'assert', width: 180},
    {title: '描述', dataIndex: 'description', key: 'description'},
]
