<!--
  单步调试当前步骤截图面板
  职责：展示当前步骤 Base64 截图，无截图时展示空状态

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 可直接用于 img src 的 data URI 截图地址
  src: string
}>()
</script>

<template>
  <div class="debug-section-title">当前步骤截图</div>
  <div class="debug-screenshot">
    <img v-if="src" :src="src" alt="当前步骤截图"/>
    <a-empty v-else description="暂无截图"/>
  </div>
</template>

<style scoped>
.debug-section-title {
  margin-top: 8px;
  font-size: 13px;
  font-weight: 600;
}

.debug-screenshot {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 180px;
  padding: 8px;
  border: 1px dashed #d9d9d9;
  border-radius: 8px;
  background: #fafafa;
}

.debug-screenshot img {
  max-width: 100%;
  max-height: 320px;
  object-fit: contain;
}
</style>
