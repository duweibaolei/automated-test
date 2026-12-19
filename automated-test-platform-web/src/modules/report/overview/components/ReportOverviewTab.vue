<!--
  报告概览标签页
  渲染报告筛选、概览统计与报告详情布局，转发子组件操作

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 当前报告
  report: TestReport
  // 报告概览
  overview: ReportOverview
  // 通过率趋势
  trend: PassRateTrendPoint[]
  // 时间范围
  range: ReportRange
  // 失败用例
  failedCases: FailedCaseDetail[]
  // 缺陷列表
  defects: DefectRecord[]
}>()

const emit = defineEmits<{
  'update:range': [value: ReportRange]
  mark: [item: FailedCaseDetail]
  'create-defect': [caseNo: string]
  create: []
  flow: [item: DefectRecord]
  close: [item: DefectRecord]
  reopen: [item: DefectRecord]
  'edit-defect': [item: DefectRecord]
  remove: [item: DefectRecord]
  'edit-note': []
  'analyze-root-cause': [item: FailedCaseDetail]
}>()

const range = computed<ReportRange>({
  get: () => props.range,
  set: (value) => emit('update:range', value),
})

const cards = computed(() => buildReportCards(props.report))
const infoRows = computed(() => buildReportInfo(props.report))

// 当前登录用户，作为备注编辑人展示
const auth = useAuthStore()
</script>

<template>
  <div>
    <PageToolbar>
      <template #left>
        <RadioFilterBar v-model="range" :options="REPORT_RANGE_OPTIONS"/>
        <span class="text-muted">报告总数 {{ overview.todayReports }} 份</span>
      </template>
      <template #right>
        <StatusTag :meta="metaOf(REPORT_STATUS_META, report.status)"/>
        <span class="mono text-muted">{{ report.reportNo }}</span>
      </template>
    </PageToolbar>

    <StatGrid :cards="cards"/>

    <div class="report-layout">
      <div class="report-main">
        <PassRateTrendCard :trend="trend"/>
        <FailedCaseList
            :cases="failedCases"
            @mark="emit('mark', $event)"
            @create-defect="emit('create-defect', $event)"
            @analyze-root-cause="emit('analyze-root-cause', $event)"
        />
      </div>

      <div class="report-side">
        <ReportInfoCard :rows="infoRows"/>
        <DefectListCard
            :defects="defects"
            @close="emit('close', $event)"
            @create="emit('create')"
            @edit="emit('edit-defect', $event)"
            @flow="emit('flow', $event)"
            @remove="emit('remove', $event)"
            @reopen="emit('reopen', $event)"
        />
        <ReportNoteCard
            :created-at="report.createdAt"
            :editor="auth.displayName"
            :note="report.manualNote"
            @edit="emit('edit-note')"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.report-layout {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(300px, 1fr);
  gap: 16px;
  align-items: start;
}

@media (max-width: 1200px) {
  .report-layout {
    grid-template-columns: minmax(0, 1fr);
  }
}

.report-main,
.report-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.report-main .section-card,
.report-side .section-card {
  margin-bottom: 0;
}
</style>
