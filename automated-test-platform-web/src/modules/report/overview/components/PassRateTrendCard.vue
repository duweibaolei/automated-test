<!--
  通过率趋势卡片
  渲染近 7 天通过率折线图

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 趋势数据
  trend: PassRateTrendPoint[]
}>()

const option = computed(() => buildPassRateTrendOption(props.trend))
</script>

<template>
  <SectionCard class="section-card" title="通过率趋势">
    <!-- 无趋势数据时展示空态，避免初始化空坐标系 -->
    <a-empty v-if="trend.length === 0" description="暂无趋势数据"/>
    <BaseChart v-else :option="option" height="240px"/>
  </SectionCard>
</template>
