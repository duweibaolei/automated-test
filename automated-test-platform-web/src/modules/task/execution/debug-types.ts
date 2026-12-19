/**
 * 执行记录相关类型
 *
 * 单步调试会话独立于任务执行记录，不产生 task_execution 与步骤结果数据。
 *
 * @Author ByDWL
 */

// 单步调试会话状态
export type DebugSessionStatus = 'CREATED' | 'RUNNING' | 'PAUSED' | 'COMPLETED' | 'STOPPED' | 'FAILED' | 'EXPIRED'

// 单步调试会话详情，对应 DebugSessionDetailVO
export interface DebugSessionDetail {
    id: Id
    executionId: Id
    taskId?: Id
    caseId: Id
    caseName?: string
    nodeId: Id
    status: DebugSessionStatus
    currentStepOrder: number
    totalSteps: number
    // 当前步骤截图（Base64，不含 data URI 前缀）
    currentScreenshot?: string
    // 错误信息（后端当前无该列，失败时由前端按状态兜底）
    errorMessage?: string
    lastEventAt?: string
    expiresAt?: string
    createdBy?: Id
    createdAt?: string
    updatedAt?: string
}
