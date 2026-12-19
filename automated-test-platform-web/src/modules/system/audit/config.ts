/**
 * 审计日志表格与结果、耗时文案
 *
 * @Author ByDWL
 */
import {AUDIT_RESULT} from '@/constants/status'
import type {TableCellRenderer} from '@/components/tableCells'
import {displayCell, tagCell, textCell} from '@/components/tableCells'

// 操作对象文案：类型#ID，任一为空显示 -
function targetLabel(record: AuditLogItem): string {
    if (!record.targetType || !record.targetId) {
        return '-'
    }
    return `${record.targetType}#${record.targetId}`
}

// 需要自定义展示的列；未配置的列保持 Ant Design 默认文本渲染
export const AUDIT_CELL_RENDERERS: Record<string, TableCellRenderer<AuditLogItem>> = {
    createdAt: displayCell<AuditLogItem>((record) => record.createdAt, 'datetime'),
    operatorName: displayCell<AuditLogItem>((record) => record.operatorName),
    target: textCell<AuditLogItem>((record) => targetLabel(record)),
    sourceIp: displayCell<AuditLogItem>((record) => record.sourceIp),
    result: tagCell<AuditLogItem>(
        (record) => formatAuditResult(record.result),
        (record) => (record.result === AUDIT_RESULT.SUCCESS ? 'green' : 'red'),
    ),
    durationMs: textCell<AuditLogItem>((record) => formatAuditDuration(record.durationMs)),
}

export const AUDIT_LOG_TABLE_COLUMNS: TableColumnsType<AuditLogItem> = [
    {title: '操作时间', dataIndex: 'createdAt', key: 'createdAt', width: 170},
    {title: '操作人', dataIndex: 'operatorName', key: 'operatorName', width: 140},
    {title: '模块', dataIndex: 'module', key: 'module', width: 140},
    {title: '动作', dataIndex: 'action', key: 'action', width: 160},
    {title: '对象', key: 'target', width: 180},
    {title: 'IP', dataIndex: 'sourceIp', key: 'sourceIp', width: 140},
    {title: '结果', dataIndex: 'result', key: 'result', width: 90},
    {title: '耗时', dataIndex: 'durationMs', key: 'durationMs', width: 100},
]

// 审计结果文案：SUCCESS → 成功、FAILURE → 失败，其他保留原值
export function formatAuditResult(result?: string | null): string {
    if (result === AUDIT_RESULT.SUCCESS) {
        return '成功'
    }
    if (result === AUDIT_RESULT.FAILURE) {
        return '失败'
    }
    return result || '-'
}

// 审计耗时文案：空值 → -，数字 → `${ms} ms`
export function formatAuditDuration(ms?: number | null): string {
    if (ms === undefined || ms === null) {
        return '-'
    }
    return `${ms} ms`
}
