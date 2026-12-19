<!--
  变更分析统计概览卡片
  职责：展示后端统计概览接口返回的分析总数、执行状态与风险分布

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 统计概览，加载失败时为 null
  statistics: ChangeAnalysisStatistics | null
}>()

function count(value?: number | null): number {
  return value ?? 0
}
</script>

<template>
  <a-row :gutter="12" class="overview-row">
    <a-col :md="8" :xs="24">
      <SectionCard class="overview-card">
        <div class="overview-card__label">变更分析总数</div>
        <div class="overview-card__value">{{ count(statistics?.total) }}</div>
        <div class="overview-card__meta">
          <span>自动触发 {{ count(statistics?.autoTriggered) }}</span>
          <span>手动触发 {{ count(statistics?.manualTriggered) }}</span>
        </div>
      </SectionCard>
    </a-col>
    <a-col :md="8" :xs="24">
      <SectionCard class="overview-card">
        <div class="overview-card__label">执行状态</div>
        <div class="overview-card__value">{{ count(statistics?.completed) }}</div>
        <div class="overview-card__meta">
          <span>已完成 {{ count(statistics?.completed) }}</span>
          <span>执行中 {{ count(statistics?.running) }}</span>
          <span>失败 {{ count(statistics?.failed) }}</span>
        </div>
      </SectionCard>
    </a-col>
    <a-col :md="8" :xs="24">
      <SectionCard class="overview-card">
        <div class="overview-card__label">风险分布（生效等级）</div>
        <div class="overview-card__value">{{ count(statistics?.highRisk) }}</div>
        <div class="overview-card__meta">
          <span><i class="dot dot--high"/>高 {{ count(statistics?.highRisk) }}</span>
          <span><i class="dot dot--medium"/>中 {{ count(statistics?.mediumRisk) }}</span>
          <span><i class="dot dot--low"/>低 {{ count(statistics?.lowRisk) }}</span>
        </div>
      </SectionCard>
    </a-col>
  </a-row>
</template>

<style scoped>
.overview-row {
  margin-bottom: 16px;
}

.overview-card {
  height: 100%;
  border-radius: 10px;
}

.overview-card__label {
  font-size: 13px;
  color: rgba(0, 0, 0, 0.45);
}

.overview-card__value {
  margin: 6px 0 8px;
  font-size: 26px;
  font-weight: 600;
  line-height: 1;
  color: #0f172a;
}

.overview-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.55);
}

.dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  margin-right: 4px;
  border-radius: 50%;
  vertical-align: middle;
}

.dot--high {
  background: #dc2626;
}

.dot--medium {
  background: #d97706;
}

.dot--low {
  background: #16a34a;
}
</style>
