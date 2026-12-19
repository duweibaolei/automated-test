<!--
  描述列表
  职责：通过配置组合只读字段，支持按字段名自定义内容

  @Author ByDWL
-->

<script generic="Model extends object = object" lang="ts" setup>
const props = withDefaults(
    defineProps<{
      // 描述项配置，仅使用 label、name、span、visible、props
      fields: FieldSchema<Model>[]
      // 数据对象
      data: Model
      // 每行列数
      column?: number
      // 是否显示边框
      bordered?: boolean
      // 尺寸
      size?: 'default' | 'middle' | 'small'
    }>(),
    {
      column: 2,
      bordered: true,
      size: 'small',
    },
)

const record = computed(() => props.data as Record<string, unknown>)

function displayValue(field: FieldSchema<Model>): string | number | boolean | null | undefined {
  const value = record.value[field.name]
  return field.formatter
      ? field.formatter(value, props.data)
      : (value as string | number | boolean | null | undefined)
}

function isVisible(field: FieldSchema<Model>): boolean {
  if (typeof field.visible === 'function') {
    return field.visible(props.data)
  }
  return field.visible !== false
}
</script>

<template>
  <a-descriptions :bordered="bordered" :column="column" :size="size">
    <template v-for="field in fields" :key="field.name">
      <a-descriptions-item v-if="isVisible(field)" :label="field.label" :span="field.span ?? 1">
        <slot :name="field.name" :record="data" :value="record[field.name]">
          <DisplayValue
              :empty-text="field.emptyText ?? '-'"
              :type="field.display ?? 'text'"
              :value="displayValue(field)"
          />
        </slot>
      </a-descriptions-item>
    </template>
  </a-descriptions>
</template>
