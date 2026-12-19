<!--
  趋势图表
  渲染通过率趋势与用例来源分布两张图表

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 质量趋势数据
  trend: QualityTrendPoint[]
  // 用例来源分布
  sources: CaseSourceDistribution[]
}>()

const trendOption = computed(() => buildQualityTrendOption(props.trend))
const sourceOption = computed(() => buildSourceDistributionOption(props.sources))
</script>

<template>
  <div class="chart-grid">
    <SectionCard title="用例通过率趋势">
      <BaseChart :option="trendOption" height="300px"/>
    </SectionCard>
    <SectionCard title="用例来源分布">
      <BaseChart :option="sourceOption" height="300px"/>
    </SectionCard>
  </div>
</template>

<style scoped>
.chart-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(360px, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}
</style>
