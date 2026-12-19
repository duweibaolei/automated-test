<!--
  状态标签

  @Author ByDWL
-->

<script lang="ts" setup>
const props = withDefaults(
    defineProps<{
      meta: StatusMeta
      bordered?: boolean
    }>(),
    {bordered: false},
)
</script>

<template>
  <a-tag :bordered="props.bordered" :color="props.meta.color">{{ props.meta.label }}</a-tag>
</template>
