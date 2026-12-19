/**
 * 表格单元格渲染辅助
 * 职责：为列映射提供文本、展示值、标签和状态标签的统一渲染函数；
 *       行操作、权限确认与复杂业务内容仍由各功能自行实现
 *
 * @Author ByDWL
 */
import {Badge, Tag} from 'ant-design-vue'
import type {CSSProperties, VNodeChild} from 'vue'
import {h} from 'vue'
import DisplayValue from './DisplayValue.vue'
import StatusTag from './StatusTag.vue'

export type TableCellRenderer<RecordType extends object = Record<string, unknown>> = (record: RecordType) => VNodeChild

export function textCell<RecordType extends object>(
    text: (record: RecordType) => string | number | null | undefined,
    className?: string,
    style?: CSSProperties | ((record: RecordType) => CSSProperties),
): TableCellRenderer<RecordType> {
    return (record) => {
        const content = text(record) ?? '-'
        const resolvedStyle = typeof style === 'function' ? style(record) : style
        return className || resolvedStyle ? h('span', {class: className, style: resolvedStyle}, content) : content
    }
}

export function displayCell<RecordType extends object>(
    value: (record: RecordType) => string | number | boolean | null | undefined,
    type: 'text' | 'datetime' | 'date' | 'code' | 'number' = 'text',
    emptyText = '-',
    className?: string,
): TableCellRenderer<RecordType> {
    return (record) => h(DisplayValue, {value: value(record), type, emptyText, class: className})
}

export function tagCell<RecordType extends object>(
    content: (record: RecordType) => string,
    color: (record: RecordType) => string | undefined,
): TableCellRenderer<RecordType> {
    return (record) => h(Tag, {color: color(record)}, () => content(record))
}

export function statusCell<RecordType extends object>(
    meta: (record: RecordType) => StatusMeta,
): TableCellRenderer<RecordType> {
    return (record) => h(StatusTag, {meta: meta(record)})
}

export function badgeCell<RecordType extends object>(
    status: (record: RecordType) => 'success' | 'processing' | 'default' | 'error' | 'warning',
    text: (record: RecordType) => string,
): TableCellRenderer<RecordType> {
    return (record) => h(Badge, {status: status(record), text: text(record)})
}

export function tagsCell<RecordType extends object>(
    tags: (record: RecordType) => { key: string; label: string; color?: string }[],
    emptyText = '-',
): TableCellRenderer<RecordType> {
    return (record) => {
        const items = tags(record)
        if (!items.length) {
            return h('span', {class: 'text-muted'}, emptyText)
        }
        return items.map((tag) => h(Tag, {key: tag.key, color: tag.color}, () => tag.label))
    }
}
