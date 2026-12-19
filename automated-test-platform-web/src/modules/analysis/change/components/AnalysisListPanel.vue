<!--
  变更分析列表面板
  职责：渲染后端返回的分析记录列表，支持服务端分页与选中切换

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 分析记录
  analyses: ChangeAnalysis[]
  // 当前选中的分析 ID
  selectedId: Id | null
  // 当前页码
  page: number
  // 每页条数
  pageSize: number
  // 后端返回的总数
  total: number
}>()

const emit = defineEmits<{
  select: [id: Id]
  'page-change': [page: number, pageSize: number]
}>()

function handlePageChange(page: number, pageSize: number): void {
  emit('page-change', page, pageSize)
}

function riskMeta(analysis: ChangeAnalysis) {
  return metaOf(RISK_LEVEL_META, effectiveRiskLevel(analysis))
}

// 仓库与分支文案，仓库名缺失时只展示分支
function repoBranchLabel(analysis: ChangeAnalysis): string {
  const branch = formatNullableText(analysis.branch)
  return analysis.repoName ? `${analysis.repoName} · ${branch}` : branch
}
</script>

<template>
  <SectionCard class="panel-card">
    <div class="section-title">
      <span>变更分析记录</span>
      <span class="text-muted">共 {{ total }} 条</span>
    </div>

    <a-empty v-if="analyses.length === 0" description="暂无变更分析记录"/>

    <div v-else class="analysis-list">
      <button
          v-for="analysis in analyses"
          :key="analysis.id"
          :class="{'analysis-item--active': analysis.id === selectedId}"
          class="analysis-item"
          type="button"
          @click="emit('select', analysis.id)"
      >
        <div class="analysis-item__top">
          <span class="mono analysis-no">{{ analysis.analysisNo }}</span>
          <StatusTag :meta="riskMeta(analysis)"/>
        </div>
        <div class="analysis-item__title">{{ repoBranchLabel(analysis) }}</div>
        <div class="analysis-item__meta">
          <StatusTag :meta="metaOf(ANALYSIS_STATUS_META, analysis.status)"/>
          <StatusTag :meta="metaOf(TRIGGER_SOURCE_META, analysis.triggerSource)"/>
        </div>
        <div class="analysis-item__meta">
          <span>提交 {{ analysis.commitCount ?? 0 }}</span>
          <span>影响范围 {{ analysis.affectedScopeCount ?? 0 }}</span>
        </div>
        <div class="analysis-item__meta">
          <span class="mono">{{ formatCommitRange(analysis) }}</span>
        </div>
        <div class="analysis-item__meta">
          <DisplayValue :value="analysis.createdAt" type="datetime"/>
        </div>
      </button>
    </div>

    <TablePagination
        v-if="total > 0"
        :current="page"
        :page-size="pageSize"
        :total="total"
        show-less-items
        size="small"
        @change="handlePageChange"
    />
  </SectionCard>
</template>

<style scoped>
.panel-card {
  border-radius: 10px;
}

.analysis-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 560px;
  overflow-y: auto;
}

.analysis-item {
  width: 100%;
  padding: 12px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e8edf5;
  border-radius: 8px;
  transition: border-color 0.15s ease,
  box-shadow 0.15s ease;
}

.analysis-item:hover {
  border-color: #93c5fd;
}

.analysis-item--active {
  background: #f0f6ff;
  border-color: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.08);
}

.analysis-item__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.analysis-no {
  font-weight: 600;
  color: #2563eb;
}

.analysis-item__title {
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 500;
  color: #0f172a;
}

.analysis-item__meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}
</style>
