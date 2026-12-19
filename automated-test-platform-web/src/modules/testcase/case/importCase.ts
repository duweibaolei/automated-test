/**
 * 用例导入展示辅助
 * 职责：导入行状态标签与行级错误文案，供跨页复用的导入弹窗使用
 *
 * @Author ByDWL
 */

// 导入行状态标签文案与颜色
const IMPORT_ROW_STATUS_META: Record<CaseImportRowStatus, { label: string; color: string }> = {
    VALID: {label: '有效', color: 'green'},
    SUGGEST_UPDATE: {label: '建议更新', color: 'orange'},
    DUPLICATE_AUTO: {label: '自动重复', color: 'gold'},
    INVALID: {label: '无效', color: 'red'},
}

// 取导入行状态标签
export function importRowStatusMeta(status: CaseImportRowStatus): { label: string; color: string } {
    return IMPORT_ROW_STATUS_META[status]
}

// 拼接行级错误信息，无错误时显示占位符
export function formatImportErrors(errors?: string[]): string {
    return errors && errors.length > 0 ? errors.join('；') : '-'
}
