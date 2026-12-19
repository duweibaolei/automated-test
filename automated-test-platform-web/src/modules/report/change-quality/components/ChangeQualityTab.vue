<!--
  变更质量标签页
  渲染变更质量筛选、概览统计与质量明细表格

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 变更质量明细
  items: ChangeQualityItem[]
  // 概览统计
  overview: ChangeQualityOverview
}>()

const emit = defineEmits<{
  associate: []
  export: []
  detail: [item: ChangeQualityItem]
}>()

const range = ref<string>(CHANGE_RANGE_OPTIONS[0].value)

const cards = computed(() => buildChangeQualityCards(props.overview))

// 用例粒度列
const CASE_COLUMNS: TableColumnsType<ChangeCaseQualityItem> = [
  {title: '用例', dataIndex: 'caseNo', key: 'caseName'},
  {title: '执行次数', dataIndex: 'executionCount', key: 'executionCount', width: 100},
  {title: '通过/失败', key: 'caseResult', width: 120},
  {title: '用例通过率', dataIndex: 'passRate', key: 'casePassRate', width: 120},
  {title: '缺陷数', dataIndex: 'defectCount', key: 'caseDefects', width: 100},
]

const cellRenderers = {
  passRate: textCell<ChangeQualityItem>(
      (record) => formatPercent(record.passRate),
      undefined,
      (record) => ({color: passRateColor(record.passRate)}),
  ),
  caseCount: textCell<ChangeQualityItem>((record) => `${record.cases?.length ?? 0} 个`),
}

const caseCellRenderers = {
  caseResult: textCell<ChangeCaseQualityItem>((record) => `${record.passedCount} / ${record.failedCount}`),
  casePassRate: textCell<ChangeCaseQualityItem>(
      (record) => formatPercent(record.passRate),
      undefined,
      (record) => ({color: passRateColor(record.passRate)}),
  ),
  caseDefects: textCell<ChangeCaseQualityItem>((record) => `${record.defectCount} 个`),
}
</script>

<template>
  <div>
    <PageToolbar>
      <template #left>
        <RadioFilterBar v-model="range" :options="CHANGE_RANGE_OPTIONS"/>
      </template>
      <template #right>
        <ActionButton action="default" text="关联变更分析" @click="emit('associate')">
          <template #icon>
            <LinkOutlined/>
          </template>
        </ActionButton>
        <ActionButton action="export" text="导出变更质量报表" @click="emit('export')"/>
      </template>
    </PageToolbar>

    <StatGrid :cards="cards"/>

    <SectionCard v-if="items.length === 0">
      <a-empty description="暂无变更质量数据，任务关联变更分析并生成报告后自动统计"/>
    </SectionCard>
    <SectionCard v-else>
      <DataTable
          :cell-renderers="cellRenderers"
          :columns="CHANGE_QUALITY_COLUMNS"
          :data-source="items"
          :pagination="{pageSize: COMPACT_PAGE_SIZE}"
          :scroll="{x: 960}"
      >
        <template #bodyCell="{column, record}">
          <template v-if="column.key === 'analysisName'">
            <div class="table-primary">{{ record.analysisName }}</div>
            <div class="text-muted table-secondary">
              {{ record.analysisNo }} · {{ record.branchName }} · {{ record.version }}
            </div>
          </template>
          <template v-else-if="column.key === 'codeLines'">
            <div class="mono">
              +
              <DisplayValue :value="record.addedLines" type="number"/>
              / -
              <DisplayValue :value="record.deletedLines" type="number"/>
            </div>
            <div class="text-muted table-secondary">{{ record.codeVolumePercent }}% 代码量</div>
          </template>
          <template v-else-if="column.key === 'newDefects'">
            <div>{{ record.newDefects }} 个</div>
            <div class="text-muted table-secondary">{{ record.defectSummary }}</div>
          </template>
          <template v-else-if="column.key === 'action'">
            <ActionButton
                :show-icon="false"
                action="view"
                size="small"
                text="详情"
                type="link"
                @click="emit('detail', record as ChangeQualityItem)"
            />
          </template>
        </template>
        <template #expandedRowRender="{record}">
          <DataTable
              :cell-renderers="caseCellRenderers"
              :columns="CASE_COLUMNS"
              :data-source="(record as ChangeQualityItem).cases ?? []"
              row-key="caseId"
              size="small"
          >
            <template #bodyCell="{column, record: caseRow}">
              <template v-if="column.key === 'caseName'">
                <div>{{ caseRow.caseNo }}</div>
                <div class="text-muted table-secondary">{{ caseRow.caseName }}</div>
              </template>
            </template>
          </DataTable>
        </template>
      </DataTable>
    </SectionCard>
  </div>
</template>

<style scoped>
.table-primary {
  font-weight: 500;
}

.table-secondary {
  font-size: 12px;
}
</style>
