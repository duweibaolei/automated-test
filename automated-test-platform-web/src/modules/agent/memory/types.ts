/**
 * Agent 长期记忆类型
 *
 * @Author ByDWL
 */
import type {Id, PageQuery} from '@/types/common'

// 长期记忆，对应后端 AgentMemoryVO
export interface AgentMemory {
    id: Id
    memoryType: string
    sourceType: string
    sourceId?: Id
    patternKey?: string
    patternValue?: string
    confidence?: number
    hitCount: number
    createdAt?: string
    updatedAt?: string
}

// 记忆分页查询参数
export interface AgentMemoryQuery extends PageQuery {
    sourceType?: string
    memoryType?: string
    keyword?: string
}

// 记忆列表筛选模型，保留原有三个查询条件
export interface MemoryFilterState {
    // 两个筛选键始终存在，未选择时其值为 undefined
    sourceType: string | undefined
    memoryType: string | undefined
    keyword: string
}
