/**
 * 变更分析页面局部类型：弹窗表单
 *
 * @Author ByDWL
 */
import type {Id} from '@/types/common'
import type {RiskLevel} from '@/modules/analysis/shared/types'

// 变更列表筛选模型，与列表查询状态保持一致
export interface ChangeAnalysisFilterState {
    trigger: AnalysisFilter
    repoId?: Id
    branch?: string
}

// 手动发起分析表单
export interface ManualAnalysisForm {
    repoId?: Id
    branch: string
    startCommitHash: string
    endCommitHash: string
    commitMessage: string
    manualDescription: string
}

// 风险等级调整表单
export interface RiskAdjustForm {
    riskLevelManual?: RiskLevel
    riskAdjustReason: string
}
