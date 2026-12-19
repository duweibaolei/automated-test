<!--
  按钮式单选筛选条
  职责：渲染一组互斥筛选项并回传选中值

  @Author ByDWL
-->

<script generic="T extends string" lang="ts" setup>
const props = defineProps<{
  modelValue: T
  options: SelectOption<T>[]
  size?: 'small' | 'large' | 'default'
}>()

const emit = defineEmits<{
  'update:modelValue': [value: T]
}>()

const value = computed<T>({
  get: () => props.modelValue,
  set: (next) => emit('update:modelValue', next),
})
</script>

<template>
  <a-radio-group v-model:value="value" :size="size" button-style="solid">
    <a-radio-button v-for="option in options" :key="option.value" :value="option.value">
      {{ option.label }}
    </a-radio-button>
  </a-radio-group>
</template>
