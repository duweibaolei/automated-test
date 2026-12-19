/**
 * Schema 字段协议
 * 职责：描述常用表单与筛选字段，不绑定任何业务接口或状态
 *
 * @Author ByDWL
 */
import type {Rule} from 'ant-design-vue/es/form'
import type {SelectOption} from '@/types/common'

// 常用操作语义；自定义场景可不传 action，直接使用图标插槽
export type ActionKind =
    | 'create'
    | 'refresh'
    | 'reset'
    | 'search'
    | 'edit'
    | 'view'
    | 'import'
    | 'export'
    | 'execute'
    | 'enable'
    | 'disable'
    | 'default'

// 支持的内置字段控件，复杂字段使用 slot
export type FieldType =
    | 'input'
    | 'search'
    | 'password'
    | 'textarea'
    | 'number'
    | 'select'
    | 'radio'
    | 'checkbox'
    | 'switch'
    | 'tree-select'
    | 'date'
    | 'slot'

// 未指定模型时允许任意顶层字段名；指定模型后仅允许模型已有键
export type FieldName<Model> = keyof Model extends never ? string : Extract<keyof Model, string>

// 字段选项，支持异步选项与按当前模型计算选项
export type FieldOptions<Model extends object = object> =
    | SelectOption<string | number>[]
    | ((model: Model) => SelectOption<string | number>[])

// 通用字段配置，Model 为业务表单模型，name 限定为模型顶层键
export interface FieldSchema<Model extends object = object> {
    // 模型字段名，同时作为校验 name 和具名插槽名
    name: FieldName<Model>
    // 字段标签；筛选栏可省略
    label?: string
    // 表单项补充说明，可按当前模型生成文案
    extra?: string | ((model: Model) => string)
    // 控件类型，默认 input
    type?: FieldType
    // 占位提示
    placeholder?: string
    // 单个复选框的说明文字；配置 options 时仍渲染复选框组
    content?: string
    // 是否必填，自动生成必填规则
    required?: boolean
    // 是否只显示必填标记；用于保留页面原有手动校验与提示
    requiredMark?: boolean
    // 必填提示，默认“请填写{label}”或“请选择{label}”
    requiredMessage?: string
    // Ant Design 校验规则，与 required 合并
    rules?: Rule[]
    // 下拉、单选、复选选项
    options?: FieldOptions<Model>
    // 栅格占位，默认 24；SchemaForm 启用 row 时生效
    span?: number
    // 在当前字段前渲染整行分组标题，仅用于表单分组
    sectionTitle?: string
    // 是否显示，默认 true；可根据模型联动
    visible?: boolean | ((model: Model) => boolean)
    // 是否禁用，默认 false；可根据模型联动
    disabled?: boolean | ((model: Model) => boolean)
    // 自定义控件属性，原样传给对应 Ant Design 组件
    props?: Record<string, unknown>
    // 字段值变化回调；不承担通用表达式和跨字段自动赋值
    onChange?: (value: unknown, model: Model) => void
    // 描述列表展示类型，仅 DescriptionList 使用
    display?: 'text' | 'datetime' | 'date' | 'code' | 'number'
    // 描述列表空值文案，未配置时沿用 DisplayValue 的默认值
    emptyText?: string
    // 描述列表文本格式化；需要组件或复杂布局时仍使用同名插槽
    formatter?: (value: unknown, data: Model) => string | number | null | undefined
}

// SchemaForm 对外暴露的表单实例方法
export interface SchemaFormExpose {
    validate: () => Promise<unknown>
    resetFields: () => void
    clearValidate: (names?: string | string[]) => void
}
