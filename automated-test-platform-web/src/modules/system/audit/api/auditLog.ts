/**
 * 审计日志接口
 *
 * @Author ByDWL
 */
import {systemResource} from '../../shared/action'

const auditLogResource = systemResource('auditLog')

// 分页查询审计日志
export function getAuditLogs(params: AuditLogPageQuery): Promise<PageResult<AuditLogItem>> {
    return auditLogResource.page(params)
}
