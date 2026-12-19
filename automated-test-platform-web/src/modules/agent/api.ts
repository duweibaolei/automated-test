/**
 * Agent 会话与记忆接口
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'
import type {ConversationMessage, ConversationQuery, ConversationSession, ToolCallRecord} from './conversation/types'
import type {AgentMemory, AgentMemoryQuery} from './memory/types'

// 分页查询会话汇总
export function pageConversations(query: ConversationQuery): Promise<PageResult<ConversationSession>> {
    return actionRequest<PageResult<ConversationSession>>('agentConversation.pageConversations', query)
}

// 查询会话下的全部消息
export function listSessionMessages(sessionId: string): Promise<ConversationMessage[]> {
    return actionRequest<ConversationMessage[]>('agentConversation.listMessages', {sessionId})
}

// 查询编排运行的工具调用留痕
export function listRunToolCalls(runId: string): Promise<ToolCallRecord[]> {
    return actionRequest<ToolCallRecord[]>('agentConversation.listToolCalls', {runId})
}

// 分页查询长期记忆
export function pageMemories(query: AgentMemoryQuery): Promise<PageResult<AgentMemory>> {
    return actionRequest<PageResult<AgentMemory>>('agentMemory.pageMemories', query)
}
