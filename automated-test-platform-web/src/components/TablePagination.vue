<!--
  表格分页
  职责：统一独立分页的右对齐布局与页码、每页条数事件

  @Author ByDWL
-->

<script lang="ts" setup>
withDefaults(
    defineProps<{
      // 当前页
      current?: number
      // 每页条数
      pageSize?: number
      // 总条数
      total: number
      // 顶部间距：default 16px、compact 12px、small 8px、none 由外部容器控制
      spacing?: 'default' | 'compact' | 'small' | 'none'
    }>(),
    {
      current: undefined,
      pageSize: undefined,
      spacing: 'default',
    },
)

const emit = defineEmits<{
  'update:current': [page: number]
  'update:pageSize': [pageSize: number]
  change: [page: number, pageSize: number]
}>()

defineOptions({inheritAttrs: false})

function handleChange(page: number, pageSize: number): void {
  emit('update:current', page)
  emit('update:pageSize', pageSize)
  emit('change', page, pageSize)
}
</script>

<template>
  <div :class="`table-pagination--${spacing}`" class="table-pagination">
    <a-pagination :current="current" :page-size="pageSize" :total="total" v-bind="$attrs" @change="handleChange"/>
  </div>
</template>

<style scoped>
.table-pagination {
  display: flex;
  justify-content: flex-end;
}
</style>
