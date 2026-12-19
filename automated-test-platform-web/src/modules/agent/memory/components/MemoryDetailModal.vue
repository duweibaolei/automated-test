<!--
  Agent 记忆详情弹窗
  职责：只读展示记忆字段，弹窗开关与数据由父级受控传入

  @Author ByDWL
-->
<script lang="ts" setup>
import {formatConfidence, memoryTypeLabel, sourceTypeLabel} from '../config'
import type {AgentMemory} from '../types'

const open = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 当前查看的记忆，空时不渲染描述列表
  memory?: AgentMemory | null
}>()

// 只读字段顺序与原详情保持一致；类型、来源和置信度通过字段格式化映射展示
const detailFields: FieldSchema<AgentMemory>[] = [
  {
    name: 'memoryType',
    label: '记忆类型',
    formatter: (value) => memoryTypeLabel(value as string | undefined),
  },
  {
    name: 'sourceType',
    label: '来源类型',
    formatter: (value) => sourceTypeLabel(value as string | undefined),
  },
  {name: 'patternKey', label: '模式键'},
  {name: 'patternValue', label: '模式值'},
  {
    name: 'confidence',
    label: '置信度',
    formatter: (value) => formatConfidence(value as number | null | undefined),
  },
  {name: 'hitCount', label: '命中次数'},
  {name: 'updatedAt', label: '更新时间', display: 'datetime'},
]
</script>

<template>
  <a-modal v-model:open="open" :footer="null" title="记忆详情" width="720px">
    <DescriptionList
        v-if="props.memory"
        :column="1"
        :data="props.memory"
        :fields="detailFields"
        bordered
        size="small"
    >
      <template #patternValue>
        <pre class="memory-detail__value-block">{{ formatText(props.memory.patternValue) }}</pre>
      </template>
    </DescriptionList>
  </a-modal>
</template>

<style scoped>
.memory-detail__value-block {
  margin: 0;
  padding: 8px;
  overflow-x: auto;
  font-size: 12px;
  background: #f7f9fc;
  border-radius: 6px;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
