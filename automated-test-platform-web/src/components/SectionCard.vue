<!--
  内容区块卡片
  职责：统一无边框内容卡片，保留标题、扩展区及调用方布局类

  @Author ByDWL
-->

<script lang="ts" setup>
withDefaults(
    defineProps<{
      // 卡片标题，也可通过 title 插槽自定义
      title?: string
      // 是否显示边框，默认关闭
      bordered?: boolean
    }>(),
    {
      title: undefined,
      bordered: false,
    },
)
</script>

<template>
  <a-card :bordered="bordered" :title="title">
    <template v-if="$slots.title" #title>
      <slot name="title"/>
    </template>
    <template v-if="$slots.extra" #extra>
      <slot name="extra"/>
    </template>
    <slot/>
  </a-card>
</template>
