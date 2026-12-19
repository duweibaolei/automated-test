<!--
  质量趋势明细表
  渲染 quality_daily_stats 明细数据

  @Author ByDWL
-->
<script lang="ts" setup>
const cellRenderers = {
  passRate: textCell<QualityTrendPoint>(
      (record) => formatPercent(record.passRate),
      undefined,
      (record) => ({color: passRateColor(record.passRate)}),
  ),
  source: textCell<QualityTrendPoint>(
      (record) => `${record.autoCases} / ${record.manualCases} / ${record.hybridCases}`,
      'mono',
  ),
  automationRate: textCell<QualityTrendPoint>((record) => automationRateOf(record)),
  note: textCell<QualityTrendPoint>((record) => record.note ?? '—', 'text-muted'),
}

defineProps<{
  // 趋势明细
  points: QualityTrendPoint[]
}>()
</script>

<template>
  <SectionCard title="质量日统计明细">
    <DataTable
        :cell-renderers="cellRenderers"
        :columns="QUALITY_TREND_COLUMNS"
        :data-source="points"
        :scroll="{x: 960}"
        row-key="statDate"
    />
  </SectionCard>
</template>
