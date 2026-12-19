/**
 * Agent 会话与工具调用类型
 *
 * @Author ByDWL
 */
import type {Id, PageQuery} from '@/types/common'

// 会话汇总，对应后端 AgentConversationSessionVO
export interface ConversationSession {
    sessionId: string
    runCount: number
    messageCount: number
    lastActiveAt?: string
}

// 会话消息，对应后端 AgentConversationMessageVO
export interface ConversationMessage {
    id: Id
    sessionId: string
    runId?: string
    role: string
    content: string
    agentType?: string
    subResults?: string
    modelVersion?: string
    createdAt?: string
}

// 工具调用留痕，对应后端 AgentToolCallVO
export interface ToolCallRecord {
    id: Id
    runId?: string
    sessionId: string
    agentType: string
    toolName: string
    inputHash?: string
    outputHash?: string
    latencyMs?: number
    status: string
    errorMessage?: string
    createdAt?: string
}

// 会话分页查询参数
export interface ConversationQuery extends PageQuery {
    keyword?: string
}

// 会话历史筛选模型
export interface ConversationFilterState {
    keyword: string
}
