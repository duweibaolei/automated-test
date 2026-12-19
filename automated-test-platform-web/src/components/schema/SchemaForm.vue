<!--
  Schema 表单
  职责：按字段配置生成表单项、栅格与校验，保留字段插槽，不负责提交和业务请求

  使用示例：
  const fields: FieldSchema<UserFormState>[] = [
    { name: 'username', label: '用户名', required: true, span: 12 },
    { name: 'status', label: '状态', type: 'switch', span: 12 },
    { name: 'roleIds', label: '角色', type: 'select', options: roleOptions },
  ]
  <SchemaForm ref="formRef" :model="form" :fields="fields" @finish="handleFinish">
    <template #actions><a-button html-type="submit">保存</a-button></template>
  </SchemaForm>

  @Author ByDWL
-->

<script generic="Model extends object = object" lang="ts" setup>
const props = withDefaults(
    defineProps<{
      // 表单模型，字段更新直接作用于该对象
      model: Model
      // 字段配置
      fields: FieldSchema<Model>[]
      // 表单布局
      layout?: 'horizontal' | 'vertical' | 'inline'
      // 标签宽度，horizontal 时生效
      labelWidth?: number | string
      // 是否禁用全部字段，字段自身配置可覆盖为 false
      disabled?: boolean
    }>(),
    {
      layout: 'vertical',
      labelWidth: 110,
      disabled: false,
    },
)

const emit = defineEmits<{
  change: [name: Extract<keyof Model, string>, value: unknown, model: Model]
  search: [name: Extract<keyof Model, string>, value: unknown, model: Model]
  finish: [model: Model]
}>()

const formRef = ref<FormInstance>()
const slots = useSlots()

// 仅转发与字段同名的插槽，避免 actions 等布局插槽覆盖内置控件
const fieldSlotNames = computed(() => props.fields.map((field) => field.name).filter((name) => slots[name]))

const labelCol = computed(() => {
  if (props.layout !== 'horizontal') {
    return undefined
  }
  const width = typeof props.labelWidth === 'number' ? `${props.labelWidth}px` : props.labelWidth
  return {style: {width}}
})
const wrapperCol = computed(() => (props.layout === 'horizontal' ? {flex: 1} : undefined))

function fieldRules(field: FieldSchema<Model>): Rule[] {
  if (!field.required) {
    return field.rules ?? []
  }
  const choiceTypes = ['select', 'radio', 'tree-select', 'date']
  const action = choiceTypes.includes(field.type ?? 'input') ? '请选择' : '请输入'
  return [
    {
      required: true,
      message: field.requiredMessage ?? `${action}${field.label ?? ''}`,
      trigger: choiceTypes.includes(field.type ?? 'input') ? 'change' : 'blur',
    },
    ...(field.rules ?? []),
  ]
}

function isVisible(field: FieldSchema<Model>): boolean {
  if (typeof field.visible === 'function') {
    return field.visible(props.model)
  }
  return field.visible !== false
}

function handleFieldChange(name: Extract<keyof Model, string>, value: unknown, model: Model): void {
  emit('change', name, value, model)
}

function handleFieldSearch(name: Extract<keyof Model, string>, value: unknown, model: Model): void {
  emit('search', name, value, model)
}

function isDisabled(field: FieldSchema<Model>): boolean {
  if (typeof field.disabled === 'function') {
    return field.disabled(props.model)
  }
  return field.disabled ?? props.disabled
}

async function validate(): Promise<unknown> {
  return formRef.value?.validate()
}

function resetFields(): void {
  formRef.value?.resetFields()
}

function clearValidate(names?: string | string[]): void {
  formRef.value?.clearValidate(names)
}

defineExpose<SchemaFormExpose>({validate, resetFields, clearValidate})
</script>

<template>
  <a-form
      ref="formRef"
      :class="`schema-form--${layout}`"
      :label-col="labelCol"
      :layout="layout"
      :model="model"
      :wrapper-col="wrapperCol"
      class="schema-form"
      @finish="emit('finish', model)"
  >
    <div class="schema-form__grid">
      <template v-for="field in fields" :key="field.name">
        <div v-if="isVisible(field) && field.sectionTitle" class="schema-form__section">
          <a-divider orientation="left">{{ field.sectionTitle }}</a-divider>
        </div>
        <div
            v-if="isVisible(field)"
            :style="{gridColumn: `span ${field.span ?? 24}`}"
            class="schema-form__cell"
        >
          <a-form-item
              :class="{'schema-form__item--required-mark': field.requiredMark && !field.required}"
              :extra="typeof field.extra === 'function' ? field.extra(model) : field.extra"
              :label="field.label"
              :name="field.name"
              :rules="fieldRules(field)"
              class="schema-form__item"
          >
            <SchemaField
                :field="{...field, disabled: isDisabled(field)}"
                :model="model"
                @change="handleFieldChange"
                @search="handleFieldSearch"
            >
              <template v-for="name in fieldSlotNames" :key="name" #[name]="slotData">
                <slot :name="name" v-bind="slotData ?? {}"/>
              </template>
            </SchemaField>
          </a-form-item>
        </div>
      </template>
    </div>
    <div v-if="$slots.actions" class="schema-form__actions">
      <slot name="actions"/>
    </div>
  </a-form>
</template>

<style scoped>
.schema-form__grid {
  display: grid;
  grid-template-columns: repeat(24, minmax(0, 1fr));
  column-gap: 16px;
}

.schema-form__cell {
  min-width: 0;
}

/* requiredMark 只显示标记，不向 async-validator 注入必填规则 */
.schema-form__item--required-mark :deep(.ant-form-item-label > label::before) {
  display: inline-block;
  margin-inline-end: 4px;
  color: #ff4d4f;
  font-family: SimSun, sans-serif;
  font-size: 14px;
  line-height: 1;
  content: '*';
}

.schema-form__section {
  grid-column: 1 / -1;
}

.schema-form__actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
}

.schema-form--inline {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  gap: 8px;
}

.schema-form--inline .schema-form__grid {
  display: contents;
}

.schema-form--inline .schema-form__cell {
  flex: 0 0 auto;
}

.schema-form--inline .schema-form__item {
  margin-right: 0;
  margin-bottom: 0;
}

.schema-form--inline .schema-form__actions {
  margin-top: 0;
}

.schema-form--inline :deep(.ant-form-item-row) {
  flex-wrap: nowrap;
}
</style>
