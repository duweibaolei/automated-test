/**
 * 单步调试接口
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'

// 创建单步调试会话（后端推导任务、用例、环境与节点）
export function createDebugSession(executionId: Id): Promise<Id> {
    return actionRequest<Id>('debugSession.create', {executionId})
}

// 查询调试会话详情
export function getDebugSession(sessionId: Id): Promise<DebugSessionDetail> {
    return actionRequest<DebugSessionDetail>('debugSession.getDetail', {id: sessionId})
}

// 调试会话流转：next、continue、stop
function transitionDebugSession(sessionId: Id, operation: 'next' | 'continue' | 'stop'): Promise<void> {
    return actionRequest<void>('debugSession.transition', {id: sessionId, operation})
}

// 下一步（仅 PAUSED）
export function nextDebugSession(sessionId: Id): Promise<void> {
    return transitionDebugSession(sessionId, 'next')
}

// 继续（仅 PAUSED）
export function continueDebugSession(sessionId: Id): Promise<void> {
    return transitionDebugSession(sessionId, 'continue')
}

// 停止（终态幂等）
export function stopDebugSession(sessionId: Id): Promise<void> {
    return transitionDebugSession(sessionId, 'stop')
}
