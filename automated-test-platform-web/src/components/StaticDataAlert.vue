<!--
  静态演示数据提示
  用于后端接口尚未实现的页面，明确告知用户当前数据不是真实接口返回

  @Author ByDWL
-->

<script lang="ts" setup>
withDefaults(
    defineProps<{
      feature?: string
      description?: string
    }>(),
    {
      feature: '测试数据',
      description: '后端接口尚未实现。',
    },
)
</script>

<template>
  <a-alert class="static-alert" show-icon type="info">
    <template #message>
      <span>{{ feature ? ` ${feature}` : '' }}</span>
    </template>
    <template #description>{{ description }}</template>
  </a-alert>
</template>

<style scoped>
.static-alert {
  margin-bottom: 16px;
  border-radius: 8px;
}
</style>
