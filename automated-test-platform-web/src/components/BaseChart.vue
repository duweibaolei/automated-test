<!--
  ECharts 容器

  @Author ByDWL
-->

<script lang="ts" setup>
import * as echarts from 'echarts/core'

echarts.use([LineChart, PieChart, GraphChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

const props = withDefaults(
    defineProps<{
      option: EChartsOption
      height?: string
    }>(),
    {height: '280px'},
)

const container = ref<HTMLDivElement>()
const chart = shallowRef<ECharts>()
let observer: ResizeObserver | undefined

onMounted(() => {
  if (!container.value) {
    return
  }
  chart.value = echarts.init(container.value)
  chart.value.setOption(props.option)
  observer = new ResizeObserver(() => chart.value?.resize())
  observer.observe(container.value)
})

watch(
    () => props.option,
    (option) => chart.value?.setOption(option, true),
    {deep: true},
)

onBeforeUnmount(() => {
  observer?.disconnect()
  chart.value?.dispose()
})
</script>

<template>
  <div ref="container" :style="{width: '100%', height}"/>
</template>
