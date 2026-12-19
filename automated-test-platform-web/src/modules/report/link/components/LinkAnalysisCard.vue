<!--
  链路分析卡片
  渲染单条业务链路的通过率、节点流程与查看报告入口

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 链路数据
  link: LinkAnalysisItem
}>()

const emit = defineEmits<{
  view: [item: LinkAnalysisItem]
}>()

function rateColor(): string {
  return passRateColor(props.link.passRate)
}

function nodeRateColor(node: LinkAnalysisNode): string {
  return nodeColor(node)
}
</script>

<template>
  <SectionCard class="link-card">
    <div class="link-head">
      <div class="link-title">
        <span class="mono text-muted">{{ link.linkNo }}</span>
        <span class="link-name">{{ link.linkName }}</span>
      </div>
      <span :style="{color: rateColor()}" class="link-rate">
                {{ formatPercent(link.passRate) }}
            </span>
    </div>

    <div class="link-meta">
      <span>🔗 {{ link.nodes.length }} 节点</span>
      <span>🧪 关联用例 {{ link.executedCases }} 条</span>
      <span>✅ 通过 {{ link.executedCases - link.failedCases }}</span>
      <span>❌ 失败 {{ link.failedCases }}</span>
      <span>⚡ 平均耗时 {{ formatDuration(link.avgDurationMs) }}</span>
    </div>

    <div class="flow">
      <template v-for="(node, index) in link.nodes" :key="`${node.name}-${index}`">
        <div class="link-node">
          <div class="link-node__type">{{ node.type }}</div>
          <div class="link-node__name">{{ node.name }}</div>
          <div :style="{color: nodeRateColor(node)}" class="link-node__rate">
            {{ formatPercent(node.passRate, 0) }}
            <span v-if="node.caseCount" class="text-muted"> · {{ node.caseCount }} 用例</span>
          </div>
        </div>
        <span v-if="index < link.nodes.length - 1" class="flow-arrow">→</span>
      </template>
    </div>

    <div class="link-actions">
      <ActionButton action="view" size="small" text="查看报告" type="link" @click="emit('view', link)">
        <template #icon>
          <FileTextOutlined/>
        </template>
      </ActionButton>
    </div>
  </SectionCard>
</template>

<style scoped>
.link-card {
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.06);
}

.link-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.link-title {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 8px;
}

.link-name {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.link-rate {
  font-size: 20px;
  font-weight: 700;
}

.link-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  margin: 8px 0 12px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.55);
}

.link-node {
  min-width: 108px;
  padding: 8px 10px;
  background: #f8fafc;
  border: 1px solid #eef0f4;
  border-radius: 8px;
}

.link-node__type {
  font-size: 10px;
  font-weight: 600;
  color: #94a3b8;
  letter-spacing: 0.06em;
}

.link-node__name {
  margin-top: 2px;
  font-size: 12px;
  font-weight: 600;
  color: #0f172a;
}

.link-node__rate {
  margin-top: 2px;
  font-size: 11px;
}

.link-actions {
  margin-top: 10px;
  text-align: right;
}
</style>
