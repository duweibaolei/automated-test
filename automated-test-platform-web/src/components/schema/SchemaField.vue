<!--
  Schema 字段
  职责：按 FieldSchema 渲染单个控件，模型更新、禁用、选项与同名插槽在此收敛

  @Author ByDWL
-->

<script generic="Model extends object = object" lang="ts" setup>
const props = defineProps<{
  // 字段配置
  field: FieldSchema<Model>
  // 表单模型，字段值直接更新到该对象的顶层键
  model: Model
}>()

const emit = defineEmits<{
  change: [name: Extract<keyof Model, string>, value: unknown, model: Model]
  search: [name: Extract<keyof Model, string>, value: unknown, model: Model]
}>()

const slots = useSlots()

const modelRecord = computed(() => props.model as Record<string, unknown>)
const visible = computed(() => {
  if (typeof props.field.visible === 'function') {
    return props.field.visible(props.model)
  }
  return props.field.visible !== false
})
const disabled = computed(() => {
  if (typeof props.field.disabled === 'function') {
    return props.field.disabled(props.model)
  }
  return props.field.disabled ?? false
})
const options = computed(() => {
  if (typeof props.field.options === 'function') {
    return props.field.options(props.model)
  }
  // 复制数组以追踪业务层异步请求后的 push/splice，且不在渲染器内发起请求
  return props.field.options ? [...props.field.options] : []
})
const hasCustomSlot = computed(() => Boolean(slots[props.field.name]))
const type = computed(() => props.field.type ?? 'input')

const controlBindings = computed<Record<string, unknown>>(() => {
  const field = props.field
  const bindings: Record<string, unknown> = {
    ...field.props,
    disabled: disabled.value,
    placeholder: field.placeholder ?? field.props?.placeholder,
  }

  if (type.value === 'switch' || (type.value === 'checkbox' && !options.value.length)) {
    bindings.checked = modelRecord.value[field.name]
    bindings['onUpdate:checked'] = updateValue
  } else {
    bindings.value = modelRecord.value[field.name]
    bindings['onUpdate:value'] = updateValue
  }

  if (type.value === 'select' || type.value === 'radio' || type.value === 'checkbox') {
    bindings.options = options.value
    if (type.value === 'select') {
      bindings.allowClear = field.props?.allowClear ?? true
    }
  }
  if (type.value === 'tree-select' && !field.props?.treeData) {
    bindings.treeData = options.value
  }
  return bindings
})

function updateValue(value: unknown): void {
  const name = props.field.name as Extract<keyof Model, string>
  modelRecord.value[name] = value
  props.field.onChange?.(value, props.model)
  emit('change', name, value, props.model)
}

// 搜索按钮与回车使用最新模型值，查询时机由 FilterBar 统一向上转发
function handleSearch(value: unknown): void {
  const name = props.field.name as Extract<keyof Model, string>
  emit('search', name, value, props.model)
}
</script>

<template>
  <slot
      v-if="visible && (hasCustomSlot || field.type === 'slot')"
      :field="field"
      :model="model"
      :name="field.name"
      :update="updateValue"
      :value="modelRecord[field.name]"
  />
  <a-input-search v-else-if="visible && type === 'search'" v-bind="controlBindings" @search="handleSearch"/>
  <a-input-password v-else-if="visible && type === 'password'" v-bind="controlBindings"/>
  <a-textarea v-else-if="visible && type === 'textarea'" v-bind="controlBindings"/>
  <a-input-number v-else-if="visible && type === 'number'" v-bind="controlBindings"/>
  <a-select v-else-if="visible && type === 'select'" v-bind="controlBindings"/>
  <a-radio-group v-else-if="visible && type === 'radio'" v-bind="controlBindings"/>
  <a-checkbox v-else-if="visible && type === 'checkbox' && !options.length" v-bind="controlBindings">
    {{ field.content }}
  </a-checkbox>
  <a-checkbox-group v-else-if="visible && type === 'checkbox'" v-bind="controlBindings"/>
  <a-switch v-else-if="visible && type === 'switch'" v-bind="controlBindings"/>
  <a-tree-select v-else-if="visible && type === 'tree-select'" v-bind="controlBindings"/>
  <a-date-picker v-else-if="visible && type === 'date'" v-bind="controlBindings"/>
  <a-input v-else-if="visible" v-bind="controlBindings"/>
</template>
