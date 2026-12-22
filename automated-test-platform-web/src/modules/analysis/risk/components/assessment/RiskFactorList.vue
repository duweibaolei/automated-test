<!--
  风险因素列表
  职责：展示单条风险评估的风险因素名称、编码、贡献分与说明，兼容 NULL 与空数组

  @Author ByDWL
-->
<script lang="ts" setup>
import {formatFactorScore, formatNullableText} from '../../../shared/config'
import type {RiskFactor} from '../../../shared/types'

defineProps<{
  // 风险因素列表，null 表示后端未返回
  factors?: RiskFactor[] | null
}>()
</script>

<template>
  <div class="risk-card__factors">
    <div class="factor-title">风险因素</div>
    <div v-if="factors == null" class="text-muted">未知</div>
    <div v-else-if="factors.length === 0" class="text-muted">暂无风险因素</div>
    <div v-else class="factor-list">
      <div v-for="factor in factors" :key="factor.code ?? factor.name ?? 'factor'" class="factor-item">
        <span class="factor-name">{{ formatNullableText(factor.name) }}</span>
        <span class="mono factor-code">{{ formatNullableText(factor.code) }}</span>
        <span class="factor-score">{{ formatFactorScore(factor.score) }}</span>
        <span v-if="factor.description" class="factor-desc text-muted">
                    {{ factor.description }}
                </span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.factor-title {
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 600;
}

.factor-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.factor-item {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  font-size: 12px;
  background: #f8fafc;
  border-radius: 6px;
}

.factor-name {
  font-weight: 500;
}

.factor-code {
  color: rgba(0, 0, 0, 0.45);
}

.factor-score {
  font-weight: 600;
  color: #0f172a;
}

.factor-desc {
  flex: 1;
  min-width: 160px;
}
</style>
