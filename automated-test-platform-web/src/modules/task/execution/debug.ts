/**
 * 单步调试视图模型
 *
 * 职责：集中调试会话状态文案、执行记录可调试判定与按钮可用性，供抽屉与列表复用
 *
 * @Author ByDWL
 */
import {DEBUG_SESSION_STATUS, EXECUTION_STATUS} from '@/constants/status'
import type {DebugSessionStatus} from './debug-types'

// 可发起调试的执行终态
const DEBUGGABLE_EXECUTION_STATUSES: readonly ExecutionStatus[] = [
    EXECUTION_STATUS.PASSED,
    EXECUTION_STATUS.FAILED,
    EXECUTION_STATUS.SKIPPED,
    EXECUTION_STATUS.ERROR,
]

// 调试会话状态标签
export const DEBUG_STATUS_META: Record<DebugSessionStatus, StatusMeta> = {
    [DEBUG_SESSION_STATUS.CREATED]: {label: '已创建', color: 'default'},
    [DEBUG_SESSION_STATUS.RUNNING]: {label: '运行中', color: 'processing'},
    [DEBUG_SESSION_STATUS.PAUSED]: {label: '已暂停', color: 'warning'},
    [DEBUG_SESSION_STATUS.COMPLETED]: {label: '已完成', color: 'success'},
    [DEBUG_SESSION_STATUS.STOPPED]: {label: '已停止', color: 'default'},
    [DEBUG_SESSION_STATUS.FAILED]: {label: '已失败', color: 'error'},
    [DEBUG_SESSION_STATUS.EXPIRED]: {label: '已过期', color: 'default'},
}

// 调试按钮可用性
export interface DebugActionAvailability {
    next: boolean
    continue: boolean
    stop: boolean
}

// 取调试会话状态标签，未知状态回退为原始值
export function debugStatusMeta(status?: string | null): StatusMeta {
    if (status && status in DEBUG_STATUS_META) {
        return DEBUG_STATUS_META[status as DebugSessionStatus]
    }
    return {label: formatText(status), color: 'default'}
}

// 执行记录是否可发起单步调试（仅已结束或失败等终态可点）
export function canDebug(status?: ExecutionStatus | null): boolean {
    return status !== null && status !== undefined && DEBUGGABLE_EXECUTION_STATUSES.includes(status)
}

// 按调试会话状态给出按钮可用性
export function debugActions(status?: string | null): DebugActionAvailability {
    return {
        next: status === DEBUG_SESSION_STATUS.PAUSED,
        continue: status === DEBUG_SESSION_STATUS.PAUSED,
        stop: status === DEBUG_SESSION_STATUS.PAUSED || status === DEBUG_SESSION_STATUS.RUNNING,
    }
}
