/**
 * 审计日志类型，与后端 AuditLogVO 对齐
 *
 * @Author ByDWL
 */
import type {Id, PageQuery} from '@/types/common'

// 审计日志视图对象，对应 AuditLogVO
export interface AuditLogItem {
    id: Id
    operatorId: Id | null
    operatorName: string | null
    module: string
    action: string
    targetType: string | null
    targetId: string | null
    requestMethod: string | null
    requestPath: string | null
    sourceIp: string | null
    result: string
    errorMessage: string | null
    durationMs: number | null
    createdAt: string
}

// 审计日志分页查询参数
export interface AuditLogPageQuery extends PageQuery {
}
