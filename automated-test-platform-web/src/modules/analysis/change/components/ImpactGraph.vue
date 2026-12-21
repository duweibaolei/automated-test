<!--
  影响关系图
  职责：按分析 ID 拉取文件到影响范围的有向图，使用 ECharts graph 渲染并提示退化状态

  @Author ByDWL
-->
<script lang="ts" setup>
import {COLOR_ACCENT_BLUE} from '@/constants/theme'
import {IMPACT_GRAPH_NODE_TYPE} from '@/constants/status'

const props = defineProps<{
  // 当前选中的分析 ID
  analysisId: Id | null
}>()

const loading = ref(false)
const error = ref(false)
const graph = ref<ImpactGraph | null>(null)

// 图内节点类型集合，同时作为图例分类
const nodeTypes = computed(() => Array.from(new Set((graph.value?.nodes ?? []).map((node) => node.type))))

// 节点类型展示名：file 单独命名，其余复用影响范围类型元数据
function nodeTypeLabel(type: string): string {
  return type === IMPACT_GRAPH_NODE_TYPE.FILE ? '变更文件' : (SCOPE_TYPE_META[type as ScopeType]?.label ?? type)
}

// 边类型展示名，复用影响类型元数据
function edgeKindLabel(kind: string): string {
  return IMPACT_KIND_META[kind as ImpactKind]?.label ?? kind
}

// 悬浮提示：节点展示名称与路径，边展示起止与影响类型
function formatTooltip(params: unknown): string {
  const item = params as {
    dataType?: string
    name?: string
    value?: string
    data?: { source?: string; target?: string }
  }
  if (item.dataType === 'edge') {
    const edge = graph.value?.edges.find(
        (candidate) => candidate.from === item.data?.source && candidate.to === item.data?.target,
    )
    return `${item.data?.source ?? ''} → ${item.data?.target ?? ''}<br/>影响类型：${edge ? edgeKindLabel(edge.kind) : ''}`
  }
  return `${item.name ?? ''}<br/>${item.value ?? ''}`
}

// ECharts 图配置：力导向布局，变更文件节点突出显示
const chartOption = computed<EChartsOption>(() => {
  const data = graph.value
  if (!data) {
    return {}
  }
  return {
    tooltip: {trigger: 'item', formatter: formatTooltip},
    legend: {type: 'scroll', bottom: 0, data: nodeTypes.value.map(nodeTypeLabel)},
    series: [
      {
        type: 'graph',
        layout: 'force',
        roam: true,
        draggable: true,
        categories: nodeTypes.value.map((type) => ({name: nodeTypeLabel(type)})),
        label: {show: true, position: 'right', fontSize: 11},
        force: {repulsion: 260, edgeLength: 140, gravity: 0.08},
        edgeSymbol: ['none', 'arrow'],
        edgeSymbolSize: 8,
        lineStyle: {color: 'source', curveness: 0.08},
        data: data.nodes.map((node) => ({
          id: node.id,
          name: node.name,
          category: nodeTypes.value.indexOf(node.type),
          value: node.path,
          symbolSize: node.changed ? 42 : 30,
          itemStyle: node.changed ? {borderColor: COLOR_ACCENT_BLUE, borderWidth: 2} : undefined,
        })),
        links: data.edges.map((edge) => ({
          source: edge.from,
          target: edge.to,
          value: 1,
        })),
      },
    ],
  }
})

// 拉取图数据，切换分析时重新加载
async function load(): Promise<void> {
  if (!props.analysisId) {
    graph.value = null
    return
  }
  loading.value = true
  error.value = false
  try {
    graph.value = await getImpactGraph(props.analysisId)
  } catch {
    error.value = true
    graph.value = null
  } finally {
    loading.value = false
  }
}

watch(() => props.analysisId, load, {immediate: true})
</script>

<template>
  <SectionCard class="impact-graph">
    <a-spin :spinning="loading">
      <a-empty v-if="!analysisId" description="请选择左侧分析记录查看影响关系图"/>
      <a-empty v-else-if="error" description="影响关系图加载失败">
        <ActionButton :show-icon="false" action="refresh" text="重新加载" type="primary" @click="load"/>
      </a-empty>
      <template v-else-if="graph">
        <div class="graph-summary">
          <a-tag>{{ graph.meta.scopeCount }} 个影响范围</a-tag>
          <a-tag>{{ graph.meta.changedFileCount }} 个变更文件</a-tag>
          <a-tag>{{ graph.meta.edgeCount }} 条关系</a-tag>
          <a-tag v-if="graph.meta.starFallback" color="orange">
            部分范围缺少关联文件，已退化为变更文件星形图
          </a-tag>
        </div>
        <a-empty v-if="graph.nodes.length === 0" description="暂无可展示的影响关系"/>
        <BaseChart v-else :option="chartOption" height="440px"/>
      </template>
    </a-spin>
  </SectionCard>
</template>

<style scoped>
.impact-graph {
  min-height: 420px;
  border-radius: 10px;
}

.graph-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}
</style>
