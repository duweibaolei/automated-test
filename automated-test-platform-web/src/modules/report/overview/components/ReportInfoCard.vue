<!--
  报告信息卡片
  渲染报告元信息键值行

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 信息行
  rows: InfoRow[]
}>()
</script>

<template>
  <SectionCard class="section-card" title="报告信息">
    <div v-for="info in rows" :key="info.label" class="info-row">
      <span class="text-muted">{{ info.label }}</span>
      <span class="info-value">{{ info.value }}</span>
    </div>
  </SectionCard>
</template>

<style scoped>
.info-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 6px 0;
  font-size: 12px;
  border-bottom: 1px dashed #f1f5f9;
}

.info-row:last-child {
  border-bottom: none;
}

.info-value {
  text-align: right;
  color: #0f172a;
}
</style>
