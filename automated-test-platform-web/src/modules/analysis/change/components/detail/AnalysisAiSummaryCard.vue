<!--
  变更详情 AI 摘要卡片
  职责：展示 AI 生成状态、变更概述、测试建议与摘要来源，状态文案保留启发式降级提示

  @Author ByDWL
-->
<script lang="ts" setup>
import {AI_SUMMARY_SOURCE, AI_SUMMARY_STATUS} from '@/constants/status'
import {formatNullableText} from '@/modules/analysis/shared/config'
import type {ChangeAnalysis} from '@/modules/analysis/shared/types'

defineProps<{
  // 当前变更分析主体
  analysis: ChangeAnalysis
}>()

function aiSummaryStatusText(status?: string, error?: string) {
  if (status === AI_SUMMARY_STATUS.PENDING || status === AI_SUMMARY_STATUS.GENERATING || !status) {
    return 'AI 摘要生成中，稍后刷新详情查看'
  }
  if (status === AI_SUMMARY_STATUS.UNAVAILABLE) {
    return `AI 摘要暂不可用${error ? `：${error}` : ''}`
  }
  return ''
}

function aiSummarySectionLabel(base: string, status?: string) {
  return status === AI_SUMMARY_STATUS.GENERATED ? base : `${base}（引擎启发式）`
}
</script>

<template>
  <SectionCard class="ai-card" size="small">
    <div class="ai-card__title">AI 分析摘要</div>
    <p v-if="aiSummaryStatusText(analysis.aiSummaryStatus, analysis.aiSummaryError)" class="ai-card__status">
      {{ aiSummaryStatusText(analysis.aiSummaryStatus, analysis.aiSummaryError) }}
    </p>
    <p>
      <strong>{{ aiSummarySectionLabel('变更概述', analysis.aiSummaryStatus) }}：</strong
      >{{ formatNullableText(analysis.aiSummary) }}
    </p>
    <p>
      <strong>{{ aiSummarySectionLabel('测试建议', analysis.aiSummaryStatus) }}：</strong
      >{{ formatNullableText(analysis.aiTestSuggestion) }}
    </p>
    <p v-if="analysis.aiSummarySource">
      <strong>摘要来源：</strong
      >{{ analysis.aiSummarySource === AI_SUMMARY_SOURCE.HEURISTIC ? '服务内启发式' : '真实模型' }}
    </p>
  </SectionCard>
</template>

<style scoped>
.ai-card {
  margin-top: 16px;
  background: #f0f7ff;
  border: 1px solid #dbeafe;
  border-radius: 8px;
}

.ai-card__title {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: #1d4ed8;
}

.ai-card p {
  margin: 0 0 6px;
  font-size: 12px;
  line-height: 1.7;
  color: rgba(0, 0, 0, 0.65);
}

.ai-card .ai-card__status {
  color: #b45309;
}
</style>
