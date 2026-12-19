/**
 * 格式化工具
 *
 * @Author ByDWL
 */
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'

dayjs.extend(relativeTime)

// 日期时间：YYYY-MM-DD HH:mm
export function formatDateTime(value?: string | null, emptyText = '-'): string {
    if (!value) {
        return emptyText
    }
    const date = dayjs(value)
    return date.isValid() ? date.format('YYYY-MM-DD HH:mm') : value
}

// 日期：YYYY-MM-DD
export function formatDate(value?: string | null): string {
    if (!value) {
        return '-'
    }
    const date = dayjs(value)
    return date.isValid() ? date.format('YYYY-MM-DD') : value
}

// 相对时间，如“3 分钟前”
export function formatRelative(value?: string | null): string {
    if (!value) {
        return '-'
    }
    const date = dayjs(value)
    return date.isValid() ? date.fromNow() : value
}

// 执行耗时：毫秒 → 2m 13s
export function formatDuration(ms?: number | null): string {
    if (ms === undefined || ms === null || ms < 0) {
        return '-'
    }
    if (ms < 1000) {
        return `${ms}ms`
    }
    const totalSeconds = Math.floor(ms / 1000)
    const hours = Math.floor(totalSeconds / 3600)
    const minutes = Math.floor((totalSeconds % 3600) / 60)
    const seconds = totalSeconds % 60
    if (hours > 0) {
        return `${hours}h ${minutes}m`
    }
    if (minutes > 0) {
        return `${minutes}m ${seconds}s`
    }
    return `${seconds}s`
}

// 百分比：94.2 → "94.2%"
export function formatPercent(value?: number | null, fractionDigits = 1): string {
    if (value === undefined || value === null || Number.isNaN(value)) {
        return '-'
    }
    return `${value.toFixed(fractionDigits)}%`
}

// 百分比数值：part/total*100 保留指定小数位，分母为空或非正数时返回 0
export function percentOf(part?: number | null, total?: number | null, fractionDigits = 1): number {
    if (!part || !total || total <= 0) {
        return 0
    }
    return Number(((part / total) * 100).toFixed(fractionDigits))
}

// 数字千分位：1286 → "1,286"
export function formatNumber(value?: number | null, emptyText = '-'): string {
    if (value === undefined || value === null || Number.isNaN(value)) {
        return emptyText
    }
    return value.toLocaleString('zh-CN')
}

// 通用数值文本，不做千分位转换
export function formatPlainNumber(value?: number | null, emptyText = '-'): string {
    return value === undefined || value === null || Number.isNaN(value) ? emptyText : String(value)
}

// 文本空值占位；空白字符串按空值处理
export function formatText(value?: string | null, emptyText = '-'): string {
    return value === undefined || value === null || value.trim() === '' ? emptyText : value
}

// 固定小数位
export function formatFixed(value?: number | null, fractionDigits = 2, emptyText = '-'): string {
    return value === undefined || value === null || Number.isNaN(value) ? emptyText : value.toFixed(fractionDigits)
}

// 长文本截断，超出时追加省略号
export function truncateText(value?: string | null, maxLength = 60, emptyText = '-'): string {
    if (!value) {
        return emptyText
    }
    return value.length > maxLength ? `${value.slice(0, maxLength)}…` : value
}

// 敏感值脱敏
export function maskSecret(value?: string | null): string {
    if (!value) {
        return '******'
    }
    if (value.length <= 4) {
        return '******'
    }
    return `${value.slice(0, 2)}******${value.slice(-2)}`
}
