/**
 * 任务与执行后端视图对象字段镜像（仅接口层使用）
 *
 * @Author ByDWL
 */
import type {Id} from '@/types/common'

// 后端测试任务 VO
export interface BackendTask {
    id: Id
    taskNo: string
    taskName: string
    triggerSource?: string
    triggerUserId?: Id | null
    analysisId?: Id | null
    envId?: Id | null
    browserType?: string
    concurrency?: number
    retryCount?: number
    scheduleCron?: string | null
    nextFireTime?: string | null
    enabled?: number | null
    status?: string
    progress?: number
    passCount?: number
    failCount?: number
    skipCount?: number
    totalCount?: number
    startTime?: string | null
    endTime?: string | null
    durationMs?: number | null
    createdAt?: string | null
    updatedAt?: string | null
}

// 后端任务详情 VO
export interface BackendTaskDetail extends BackendTask {
    cases?: BackendTaskCase[]
}

// 后端任务关联用例 VO
export interface BackendTaskCase {
    caseId: Id
    caseNo?: string | null
    caseName?: string | null
    status?: string | null
}

// 后端执行记录 VO
export interface BackendTaskExecution {
    id: Id
    taskId: Id
    caseId: Id
    caseNo?: string | null
    caseName?: string | null
    nodeId?: Id | null
    retryIndex?: number
    status?: string
    startTime?: string | null
    endTime?: string | null
    durationMs?: number | null
    failedStep?: number | null
    errorMessage?: string | null
    screenshotUrl?: string | null
    videoUrl?: string | null
    createdAt?: string | null
}

// 后端步骤结果 VO
export interface BackendExecutionStep {
    id: Id
    executionId: Id
    stepOrder: number
    actionType: string
    assertType?: string | null
    assertPassed?: number | null
    actualValue?: string | null
    durationMs?: number | null
    errorMessage?: string | null
    locatorUsed?: string | null
    createdAt?: string | null
}

// 后端执行节点 VO
export interface BackendExecNode {
    id: Id
    nodeName: string
    nodeHost: string
    nodePort: number
    browserTypes?: string | null
    maxConcurrent?: number
    status?: string
    lastHeartbeat?: string | null
    createdAt?: string | null
    updatedAt?: string | null
}

// 后端执行节点运行负载 VO
export interface BackendExecNodeLoad {
    id: Id
    nodeName: string
    status?: string
    inFlight?: number | null
    maxConcurrent?: number | null
    loadPercent?: number | null
}

// 后端执行节点概览 VO
export interface BackendExecNodeOverview {
    total?: number
    healthy?: number
    disabled?: number
    offline?: number
    totalConcurrency?: number
    runningExecutions?: number
    queuedExecutions?: number
    minInstances?: number
    maxInstances?: number
    nodes?: BackendExecNodeLoad[]
}

// 后端执行节点伸缩配置 VO
export interface BackendExecScalingConfig {
    minInstances?: number
    maxInstances?: number
    updatedAt?: string | null
}
