/**
 * 质量报告中心页面局部类型：弹窗表单与事件载荷
 *
 * @Author ByDWL
 */
import type {Dayjs} from 'dayjs'
import type {DefectSeverity, FailureReason} from './report-types'

// 缺陷解决方式
export type DefectSolution = 'fixed' | 'duplicate' | 'wontfix' | 'case_fix' | 'env_fix'

// 手动标记失败原因表单
export interface MarkFailureForm {
    reason: FailureReason
    remark: string
}

// 录入缺陷表单
export interface CreateDefectForm {
    title: string
    severity: DefectSeverity
    caseNo: string
    commitId: string
    description: string
}

// 缺陷流转表单
export interface DefectFlowForm {
    resolvedBy: string
    resolvedAt: Dayjs
    solution: DefectSolution
    note: string
}
