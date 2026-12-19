<!--
  链路分析标签页
  渲染链路筛选、概览统计与链路卡片列表

  @Author ByDWL
-->
<script lang="ts" setup>
import {PASS_RATE_THRESHOLDS} from '@/constants/report'

const props = defineProps<{
  // 链路列表
  links: LinkAnalysisItem[]
  // 概览统计
  overview: LinkOverview
}>()

const emit = defineEmits<{
  compare: []
  export: []
  'view-report': [item: LinkAnalysisItem]
}>()

const filter = ref<LinkFilter>(FILTER_ALL_VALUE)
const domainFilter = reactive({domain: FILTER_ALL_VALUE})
const domainField: FieldSchema<{ domain: string }> = {
  name: 'domain',
  type: 'select',
  options: LINK_DOMAIN_OPTIONS,
  disabled: true,
  props: {allowClear: false, style: {width: '160px'}, title: '按业务域筛选待后端接口支持'},
}

const cards = computed(() => buildLinkOverviewCards(props.overview))

const visibleLinks = computed(() =>
    filter.value === FILTER_ALL_VALUE
        ? props.links
        : props.links.filter((item) => item.passRate < PASS_RATE_THRESHOLDS.healthy),
)
</script>

<template>
  <div>
    <PageToolbar>
      <template #left>
        <RadioFilterBar v-model="filter" :options="LINK_FILTER_OPTIONS"/>
        <SchemaField :field="domainField" :model="domainFilter"/>
      </template>
      <template #right>
        <ActionButton :show-icon="false" action="default" text="对比上一版本" @click="emit('compare')"/>
        <ActionButton action="export" text="导出链路报告" @click="emit('export')"/>
      </template>
    </PageToolbar>

    <StatGrid :cards="cards"/>

    <div class="card-list">
      <LinkAnalysisCard
          v-for="link in visibleLinks"
          :key="link.id"
          :link="link"
          @view="emit('view-report', link)"
      />

      <a-empty
          v-if="visibleLinks.length === 0"
          description="暂无链路质量数据，任务覆盖链路用例并生成报告后自动统计"
      />
    </div>
  </div>
</template>
