<!--
  风险评估面板
  职责：渲染 AI 风险评分、风险因素贡献分，承载仓库/分支/等级筛选与服务端分页

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 风险评估列表
  assessments: RiskAssessment[]
  // 加载中
  loading: boolean
  // 加载失败
  error: boolean
  // 总数
  total: number
  // 当前页码
  page: number
  // 每页条数
  pageSize: number
  // 仓库选项
  repoOptions: SelectOption<Id>[]
}>()

const emit = defineEmits<{
  search: []
  reset: []
  'page-change': [page: number, pageSize: number]
  retry: []
}>()

function handlePageChange(page: number, pageSize: number): void {
  emit('page-change', page, pageSize)
}

const repoId = defineModel<Id | undefined>('repoId', {default: undefined})
const branch = defineModel<string>('branch', {default: ''})
const riskLevel = defineModel<'all' | RiskLevel>('riskLevel', {default: FILTER_ALL_VALUE})

const filterModel: RiskFilterState = reactive({repoId, branch, riskLevel})
const filterFields = computed(() => createRiskFilterFields(props.repoOptions))

// 提取单条评估的 AI / 人工 / 生效三值
function tripleOf(item: RiskAssessment) {
  return riskLevelTriple(item)
}
</script>

<template>
  <SectionCard class="panel-card">
    <div class="section-title">
      <span>风险评估</span>
      <span class="text-muted">共 {{ total }} 条</span>
    </div>

    <FilterBar
        :fields="filterFields"
        :model="filterModel"
        :show-search-icon="false"
        search-text="查询"
        search-type="primary"
        @reset="emit('reset')"
        @search="emit('search')"
    />

    <a-spin :spinning="loading">
      <a-alert v-if="error" message="风险评估加载失败" show-icon type="error">
        <template #description>
          <ActionButton
              :show-icon="false"
              action="refresh"
              size="small"
              text="重新加载"
              type="link"
              @click="emit('retry')"
          />
        </template>
      </a-alert>

      <a-empty v-else-if="assessments.length === 0" description="暂无风险评估数据"/>

      <div v-else class="risk-list">
        <div v-for="item in assessments" :key="item.analysisId" class="risk-card">
          <div class="risk-card__head">
            <span class="mono analysis-no">{{ item.analysisNo }}</span>
            <div class="risk-card__level">
              <span class="score-label">风险分</span>
              <span class="score-value">{{ formatScore(item.riskScore) }}</span>
              <span class="score-label">AI</span>
              <StatusTag
                  v-if="tripleOf(item).ai"
                  :meta="metaOfOrUnknown(RISK_LEVEL_META, tripleOf(item).ai)"
              />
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

          <div class="risk-card__factors">
            <div class="factor-title">风险因素</div>
            <div v-if="item.riskFactors == null" class="text-muted">未知</div>
            <div v-else-if="item.riskFactors.length === 0" class="text-muted">暂无风险因素</div>
            <div v-else class="factor-list">
              <div
                  v-for="factor in item.riskFactors"
                  :key="factor.code ?? factor.name ?? 'factor'"
                  class="factor-item"
              >
                <span class="factor-name">{{ formatNullableText(factor.name) }}</span>
                <span class="mono factor-code">{{ formatNullableText(factor.code) }}</span>
                <span class="factor-score">{{ formatFactorScore(factor.score) }}</span>
                <span v-if="factor.description" class="factor-desc text-muted">
                                    {{ factor.description }}
                                </span>
              </div>
            </div>
          </div>

          <div v-if="item.riskAdjustReason" class="risk-card__reason">
            调整原因：{{ item.riskAdjustReason }}
          </div>
        </div>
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
    </a-spin>
  </SectionCard>
</template>

<style scoped>
.panel-card {
  border-radius: 10px;
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.risk-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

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

.risk-card__reason {
  margin-top: 8px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.65);
}
</style>
