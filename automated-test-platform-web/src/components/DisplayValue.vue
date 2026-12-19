<!--
  通用展示值
  职责：统一空值、日期、日期时间、代码与长文本展示，复杂内容使用默认插槽

  @Author ByDWL
-->

<script lang="ts" setup>
const props = withDefaults(
    defineProps<{
      // 原始值
      value?: string | number | boolean | null
      // 展示类型
      type?: 'text' | 'datetime' | 'date' | 'code' | 'number'
      // 空值文案
      emptyText?: string
    }>(),
    {
      value: null,
      type: 'text',
      emptyText: '-',
    },
)

const displayText = computed(() => {
  if (props.value === undefined || props.value === null || props.value === '') {
    return props.emptyText
  }
  if (props.type === 'datetime') {
    return formatDateTime(String(props.value))
  }
  if (props.type === 'date') {
    return formatDate(String(props.value))
  }
  if (props.type === 'number') {
    return formatNumber(Number(props.value))
  }
  return String(props.value)
})

const isEmpty = computed(
    () =>
        displayText.value === props.emptyText &&
        (props.value === undefined || props.value === null || props.value === ''),
)
</script>

<template>
  <slot :empty="isEmpty" :text="displayText">
    <code v-if="type === 'code' && !isEmpty" class="display-code">{{ displayText }}</code>
    <span v-else :class="{'text-muted': isEmpty}">{{ displayText }}</span>
  </slot>
</template>

<style scoped>
.display-code {
  padding: 1px 5px;
  border-radius: 4px;
  background: #f5f7fa;
  color: #c7254e;
  font-family: 'Cascadia Code', Consolas, monospace;
  font-size: 12px;
  word-break: break-all;
}
</style>
