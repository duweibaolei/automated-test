/**
 * Schema 字段显隐判断
 * 职责：统一处理字段 visible 布尔值与联动函数的显示规则
 *
 * @Author ByDWL
 */
import type {FieldSchema} from './types'

// 判断字段在当前模型下是否显示
export function isFieldVisible<Model extends object>(field: FieldSchema<Model>, model: Model): boolean {
    if (typeof field.visible === 'function') {
        return field.visible(model)
    }
    return field.visible !== false
}
