<!--
  代码变更分析页面
  流程：变更分析列表 → 查看详情 → 风险评估 → 受影响用例分析 → 支持手动发起分析/调整风险/生成回归任务

  @Author ByDWL
-->
<script lang="ts" setup>
const activeTab = ref<'detail' | 'graph' | 'risk' | 'cases'>('detail')

const {
  loading,
  total,
  pageNum,
  pageSize,
  analyses,
  listError,
  triggerFilter,
  repoFilter,
  branchFilter,
  branchOptions,
  branchLoading,
  branchRefreshing,
  statistics,
  selectedId,
  detail,
  detailLoading,
  detailError,
  repoOptions,
  repoError,
  manualModalOpen,
  submitting,
  riskModalOpen,
  riskAdjustSubmitting,
  regressionModalOpen,
  regressionSubmitting,
  selectAnalysis,
  retryDetail,
  changePage,
  refresh,
  changeRepoFilter,
  changeBranchFilter,
  refreshBranches,
  submitManualAnalysis,
  openRiskAdjust,
  submitRiskAdjust,
  openRegressionTask,
  submitRegressionTask,
} = useChangeAnalysis()

const {
  loading: riskLoading,
  total: riskTotal,
  pageNum: riskPageNum,
  pageSize: riskPageSize,
  assessments: riskAssessments,
  error: riskError,
  repoId: riskRepoId,
  branch: riskBranch,
  riskLevelFilter,
  search: riskSearch,
  reset: riskReset,
  changePage: riskChangePage,
  refresh: riskRefresh,
} = useRiskAssessment()

const {
  loading: caseLoading,
  total: caseTotal,
  pageNum: casePageNum,
  pageSize: casePageSize,
  cases: caseItems,
  error: caseError,
  affectedTypeFilter,
  handlingStatusFilter,
  changePage: caseChangePage,
  refresh: caseRefresh,
} = useAffectedCases(selectedId)

async function handleRiskAdjust(form: RiskAdjustForm): Promise<void> {
  const success = await submitRiskAdjust(form)
  if (success) {
    riskRefresh()
  }
}
</script>

<template>
  <div class="page">
    <PageHeader description="查看 Git 提交触发的变更分析记录、风险评估与受影响用例" title="代码变更分析">
      <template #extra>
        <ActionButton :loading="loading" action="refresh" @click="refresh"/>
        <ActionButton action="default" text="手动发起分析" type="primary" @click="manualModalOpen = true">
          <template #icon>
            <SearchOutlined/>
          </template>
        </ActionButton>
      </template>
    </PageHeader>

    <a-alert v-if="listError" class="page-alert" message="变更分析列表加载失败" show-icon type="error">
      <template #description>
        <span>请确认后端服务可用后重试。</span>
        <ActionButton
            :show-icon="false"
            action="refresh"
            size="small"
            text="重新加载"
            type="link"
            @click="refresh"
        />
      </template>
    </a-alert>

    <AnalysisOverviewCards :statistics="statistics"/>

    <AnalysisFilterBar
        v-model="triggerFilter"
        :branch="branchFilter"
        :branch-loading="branchLoading"
        :branch-options="branchOptions"
        :branch-refreshing="branchRefreshing"
        :repo-id="repoFilter"
        :repo-options="repoOptions"
        :total="total"
        @update:repo-id="changeRepoFilter"
        @update:branch="changeBranchFilter"
        @refresh-branches="refreshBranches"
    />

    <a-spin :spinning="loading">
      <a-row :gutter="16">
        <a-col :lg="8" :xs="24">
          <AnalysisListPanel
              :analyses="analyses"
              :page="pageNum"
              :page-size="pageSize"
              :selected-id="selectedId"
              :total="total"
              @select="selectAnalysis"
              @page-change="changePage"
          />
        </a-col>
        <a-col :lg="16" :xs="24">
          <a-tabs v-model:active-key="activeTab" class="detail-tabs">
            <a-tab-pane key="detail" tab="变更详情">
              <AnalysisDetailPanel
                  :detail="detail"
                  :error="detailError"
                  :loading="detailLoading"
                  @refresh="retryDetail"
                  @retry="retryDetail"
                  @adjust-risk="openRiskAdjust"
                  @create-regression-task="openRegressionTask"
              />
            </a-tab-pane>
            <a-tab-pane key="graph" tab="影响关系图">
              <ImpactGraph :analysis-id="selectedId"/>
            </a-tab-pane>
            <a-tab-pane key="risk" tab="风险评估">
              <RiskAssessmentPanel
                  v-model:branch="riskBranch"
                  v-model:repo-id="riskRepoId"
                  v-model:risk-level="riskLevelFilter"
                  :assessments="riskAssessments"
                  :error="riskError"
                  :loading="riskLoading"
                  :page="riskPageNum"
                  :page-size="riskPageSize"
                  :repo-options="repoOptions"
                  :total="riskTotal"
                  @reset="riskReset"
                  @retry="riskRefresh"
                  @search="riskSearch"
                  @page-change="riskChangePage"
              />
            </a-tab-pane>
            <a-tab-pane key="cases" tab="受影响用例">
              <AffectedCasePanel
                  v-model:affected-type="affectedTypeFilter"
                  v-model:handling-status="handlingStatusFilter"
                  :analysis-no="detail?.analysis.analysisNo"
                  :cases="caseItems"
                  :error="caseError"
                  :loading="caseLoading"
                  :page="casePageNum"
                  :page-size="casePageSize"
                  :selected="selectedId !== null"
                  :total="caseTotal"
                  @retry="caseRefresh"
                  @page-change="caseChangePage"
              />
            </a-tab-pane>
          </a-tabs>
        </a-col>
      </a-row>
    </a-spin>

    <ManualAnalysisModal
        v-model:open="manualModalOpen"
        :repo-error="repoError"
        :repo-options="repoOptions"
        :submitting="submitting"
        @submit="submitManualAnalysis"
    />

    <RiskAdjustModal
        v-model:open="riskModalOpen"
        :current-level="detail ? effectiveRiskLevel(detail.analysis) : undefined"
        :submitting="riskAdjustSubmitting"
        @submit="handleRiskAdjust"
    />

    <RegressionTaskModal
        v-model:open="regressionModalOpen"
        :analysis-no="detail?.analysis.analysisNo"
        :submitting="regressionSubmitting"
        @submit="submitRegressionTask"
    />
  </div>
</template>

<style scoped>
.page-alert {
  margin-bottom: 16px;
  border-radius: 8px;
}

.detail-tabs :deep(.ant-tabs-nav) {
  margin-bottom: 12px;
}
</style>
