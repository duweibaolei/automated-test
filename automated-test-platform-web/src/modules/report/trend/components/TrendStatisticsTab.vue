<!--
  趋势统计标签页
  渲染趋势筛选、概览统计、图表、SLA 指标与明细表格

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 趋势数据
  trend: QualityTrendPoint[]
  // 用例来源分布
  sources: CaseSourceDistribution[]
  // 概览统计
  overview: TrendOverview
  // 趋势时间范围
  range: TrendRange
  // 加载中
  loading?: boolean
}>()

const emit = defineEmits<{
  'update:range': [value: TrendRange]
  compare: []
  export: []
}>()

const range = computed<TrendRange>({
  get: () => props.range,
  set: (value) => emit('update:range', value),
})

const cards = computed(() => buildTrendCards(props.overview))
const slaIndicators = computed(() => buildSlaIndicators(props.overview))
</script>

<template>
  <div>
    <PageToolbar>
      <template #left>
        <RadioFilterBar v-model="range" :options="TREND_RANGE_OPTIONS"/>
      </template>
      <template #right>
        <ActionButton :show-icon="false" action="default" text="对比周期" @click="emit('compare')"/>
        <ActionButton action="export" text="导出趋势数据" @click="emit('export')"/>
      </template>
    </PageToolbar>

    <a-spin :spinning="loading">
      <StatGrid :cards="cards"/>

      <template v-if="trend.length > 0">
        <TrendCharts :sources="sources" :trend="trend"/>
        <SlaIndicatorsCard :indicators="slaIndicators"/>
        <QualityTrendTable :points="trend"/>
      </template>
      <SectionCard v-else-if="!loading">
        <a-empty description="暂无质量趋势数据"/>
      </SectionCard>
    </a-spin>
  </div>
</template>
