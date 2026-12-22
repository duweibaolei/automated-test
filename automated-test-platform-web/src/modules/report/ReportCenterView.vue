<!--
  质量报告中心
  汇聚测试报告、链路分析、变更质量与趋势统计四大 Tab，对接后端真实接口

  @Author ByDWL
-->
<script lang="ts" setup>
import {REPORT_OVERVIEW_TREND_DAYS, TREND_RANGE} from '@/constants/report'
import ReportCenterHeader from './components/ReportCenterHeader.vue'
import {createReportCenterActions} from './components/reportCenterActions'
import type {ReportSwitcherState} from './overview/config'
import {createReportSwitcherField} from './overview/config'

const activeTab = ref<ReportTab>('report')
const reportRange = ref<ReportRange>(TREND_RANGE.DAYS_7)

const {
  currentReport,
  reportOptions,
  reportLoading,
  reportError,
  reportOverview,
  failedCases,
  defects,
  linkItems,
  linkOverview,
  changeItems,
  changeOverview,
  trendPoints,
  trendRange,
  trendLoading,
  passRateTrend,
  trendOverview,
  sourceDistribution,
  noteModalOpen,
  reportActionLoading,
  exportLoading,
  selectReport,
  openNoteModal,
  submitNote,
  publishCurrentReport,
  exportCurrentReport,
  exportTrendCsv,
  markModalOpen,
  markTarget,
  createDefectOpen,
  defectCaseNo,
  defectEditTarget,
  flowModalOpen,
  flowTarget,
  openMarkModal,
  submitMark,
  analyzeRootCause,
  openDefectModal,
  openDefectEdit,
  submitDefect,
  submitDefectEdit,
  openFlowModal,
  submitFlow,
  closeDefect,
  reopenDefect,
  removeDefect,
} = useReportCenter()

// 可关联缺陷的失败用例
const defectCaseOptions = computed(() =>
    failedCases.value.map((item) => ({
      label: `${item.caseNo} ${item.caseName}`.trim(),
      value: item.caseNo,
    })),
)

// 按时间范围裁剪趋势数据
const visibleTrend = computed(() =>
    reportRange.value === TREND_RANGE.DAYS_7
        ? passRateTrend.value.slice(-REPORT_OVERVIEW_TREND_DAYS)
        : passRateTrend.value,
)

// 页面交互动作：导出菜单分发、未实现功能提示与缺陷编辑适配
const {
  onExport,
  compareLinkVersion,
  viewLinkReport,
  exportLinkReport,
  associateChangeAnalysis,
  viewChangeDetail,
  exportChangeQuality,
  compareTrendPeriod,
  editDefect,
} = createReportCenterActions({
  exportCurrentReport,
  exportTrendCsv,
  openDefectEdit,
})

// 切换同一任务不同执行次数的报告；选中值始终以当前报告为准
const reportSwitcher: ReportSwitcherState = {
  get reportId() {
    return currentReport.value?.id
  },
  set reportId(value) {
    if (value !== undefined) {
      void selectReport(String(value))
    }
  },
}
const reportSwitcherField = computed(() => createReportSwitcherField(reportOptions.value))
</script>

<template>
  <div class="page">
    <ReportCenterHeader
        :action-loading="reportActionLoading"
        :export-loading="exportLoading"
        :report="currentReport"
        @publish="publishCurrentReport"
        @create-defect="openDefectModal()"
        @export-click="onExport"
    />

    <a-tabs v-model:active-key="activeTab">
      <a-tab-pane key="report" tab="测试报告">
        <div v-if="reportOptions.length > 1" class="report-switcher">
          <span class="report-switcher__label">执行次数：</span>
          <SchemaField :field="reportSwitcherField" :model="reportSwitcher"/>
        </div>
        <a-spin :spinning="reportLoading">
          <ReportOverviewTab
              v-if="currentReport"
              v-model:range="reportRange"
              :defects="defects"
              :failed-cases="failedCases"
              :overview="reportOverview"
              :report="currentReport"
              :trend="visibleTrend"
              @close="closeDefect"
              @create="openDefectModal"
              @flow="openFlowModal"
              @mark="openMarkModal"
              @remove="removeDefect"
              @reopen="reopenDefect"
              @create-defect="openDefectModal"
              @analyze-root-cause="analyzeRootCause"
              @edit-defect="editDefect"
              @edit-note="openNoteModal"
          />
          <a-empty v-else-if="!reportLoading" :description="reportError || '暂无测试报告'"/>
        </a-spin>
      </a-tab-pane>

      <a-tab-pane key="link" tab="链路分析">
        <LinkAnalysisTab
            :links="linkItems"
            :overview="linkOverview"
            @compare="compareLinkVersion"
            @export="exportLinkReport"
            @view-report="viewLinkReport"
        />
      </a-tab-pane>

      <a-tab-pane key="change" tab="变更质量">
        <ChangeQualityTab
            :items="changeItems"
            :overview="changeOverview"
            @associate="associateChangeAnalysis"
            @detail="viewChangeDetail"
            @export="exportChangeQuality"
        />
      </a-tab-pane>

      <a-tab-pane key="trend" tab="趋势统计">
        <TrendStatisticsTab
            v-model:range="trendRange"
            :loading="trendLoading"
            :overview="trendOverview"
            :sources="sourceDistribution"
            :trend="trendPoints"
            @compare="compareTrendPeriod"
            @export="exportTrendCsv"
        />
      </a-tab-pane>
    </a-tabs>

    <MarkFailureModal v-model:open="markModalOpen" :target="markTarget" @submit="submitMark"/>

    <DefectFlowModal v-model:open="flowModalOpen" :target="flowTarget" @submit="submitFlow"/>

    <ReportNoteModal
        v-model:open="noteModalOpen"
        :loading="reportActionLoading"
        :report="currentReport"
        @submit="submitNote"
    />

    <CreateDefectModal
        v-model:open="createDefectOpen"
        :case-options="defectCaseOptions"
        :commit-options="[]"
        :initial-case-no="defectCaseNo"
        :mode="defectEditTarget ? 'edit' : 'create'"
        :target="defectEditTarget"
        @submit="defectEditTarget ? submitDefectEdit($event) : submitDefect($event)"
    />
  </div>
</template>

<style scoped>
.report-switcher {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.report-switcher__label {
  color: var(--color-text-secondary, #666);
}
</style>
