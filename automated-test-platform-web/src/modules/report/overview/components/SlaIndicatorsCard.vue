<!--
  SLA 指标卡片
  渲染质量关键指标达标情况

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // SLA 指标
  indicators: SlaIndicator[]
}>()

function statusClass(status: SlaIndicator['status']): string {
  return `sla-${status}`
}
</script>

<template>
  <SectionCard class="section-card" title="质量关键指标">
    <div class="sla-grid">
      <div v-for="item in indicators" :key="item.label" class="sla-item">
        <span class="text-muted">{{ item.label }}</span>
        <span :class="statusClass(item.status)">{{ item.value }}</span>
      </div>
    </div>
  </SectionCard>
</template>

<style scoped>
.sla-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
}

.sla-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 12px;
  background: #f8fafc;
  border-radius: 8px;
  font-size: 13px;
}

.sla-pass {
  color: #16a34a;
}

.sla-warn {
  color: #f59e0b;
}

.sla-fail {
  color: #dc2626;
}
</style>
