<!--
  单条风险评估卡片
  职责：展示分析编号、风险分与 AI/人工/生效三值、规模与计数指标、最新提交、风险因素及调整原因

  @Author ByDWL
-->
<script lang="ts" setup>
import {metaOfOrUnknown, RISK_LEVEL_META} from '@/utils/status'
import {formatCount, formatNullableText, formatScore, formatSizeParts, riskLevelTriple} from '../../../shared/config'
import type {RiskAssessment} from '../../../shared/types'
import RiskFactorList from './RiskFactorList.vue'

defineProps<{
  // 单条风险评估
  item: RiskAssessment
}>()

// 提取单条评估的 AI / 人工 / 生效三值
function tripleOf(item: RiskAssessment) {
  return riskLevelTriple(item)
}
</script>

<template>
  <div class="risk-card">
    <div class="risk-card__head">
      <span class="mono analysis-no">{{ item.analysisNo }}</span>
      <div class="risk-card__level">
        <span class="score-label">风险分</span>
        <span class="score-value">{{ formatScore(item.riskScore) }}</span>
        <span class="score-label">AI</span>
        <StatusTag v-if="tripleOf(item).ai" :meta="metaOfOrUnknown(RISK_LEVEL_META, tripleOf(item).ai)"/>
        <span v-else class="text-muted">-</span>
        <span class="score-label">人工</span>
        <StatusTag
            v-if="tripleOf(item).manual"
            :meta="metaOfOrUnknown(RISK_LEVEL_META, tripleOf(item).manual)"
        />
        <span v-else class="text-muted">-</span>
        <span class="score-label">生效</span>
        <StatusTag
            v-if="tripleOf(item).effective"
            :meta="metaOfOrUnknown(RISK_LEVEL_META, tripleOf(item).effective)"
        />
        <span v-else class="text-muted">-</span>
      </div>
    </div>

    <div class="risk-card__meta">
      <span>分支：{{ formatNullableText(item.branch) }}</span>
      <span>提交数：{{ formatCount(item.commitCount) }}</span>
      <span>变更规模：{{ formatSizeParts(item.additions, item.deletions, item.changedFiles) }}</span>
      <span>影响范围：{{ formatCount(item.affectedScopeCount) }}</span>
      <span>影响用例：{{ formatCount(item.affectedCaseCount) }}</span>
      <span>待处理：{{ formatCount(item.pendingCaseCount) }}</span>
      <span>需更新：{{ formatCount(item.needUpdateCount) }}</span>
      <span>需新增：{{ formatCount(item.needNewCount) }}</span>
    </div>

    <div class="risk-card__commit">
      <span>最新提交：{{ formatNullableText(item.latestCommitHash) }}</span>
      <span>{{ formatNullableText(item.latestCommitMessage) }}</span>
      <span>{{ formatNullableText(item.latestCommitAuthor) }}</span>
      <DisplayValue :value="item.latestCommitTime" empty-text="未知" type="datetime"/>
    </div>

    <RiskFactorList :factors="item.riskFactors"/>

    <div v-if="item.riskAdjustReason" class="risk-card__reason">调整原因：{{ item.riskAdjustReason }}</div>
  </div>
</template>

<style scoped>
.risk-card {
  padding: 14px;
  background: #fff;
  border: 1px solid #e8edf5;
  border-radius: 10px;
}

.risk-card__head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}

.analysis-no {
  font-weight: 600;
  color: #2563eb;
}

.risk-card__level {
  display: flex;
  align-items: center;
  gap: 8px;
}

.score-label {
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}

.score-value {
  font-size: 20px;
  font-weight: 700;
  color: #0f172a;
}

.risk-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  margin-bottom: 6px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.65);
}

.risk-card__commit {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  margin-bottom: 10px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}

.risk-card__reason {
  margin-top: 8px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.65);
}
</style>
