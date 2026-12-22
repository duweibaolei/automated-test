<!--
  Agent 记忆列表

  只读展示长期记忆；记忆不参与意图识别与编排决策，详情按钮受按钮权限控制
  @Author ByDWL
-->
<script lang="ts" setup>
import {
  formatConfidence,
  MEMORY_COLUMNS,
  MEMORY_FILTER_FIELDS,
  memoryTypeLabel,
  sourceTypeLabel,
  truncateValue,
} from './config'
import MemoryDetailModal from './components/MemoryDetailModal.vue'

const authStore = useAuthStore()

const {
  memories,
  loading,
  filters,
  detailVisible,
  detailMemory,
  pagination,
  search,
  reset,
  handleTableChange,
  openDetail,
} = useMemoryList()

const cellRenderers = {
  memoryType: textCell<AgentMemory>((record) => memoryTypeLabel(record.memoryType)),
  sourceType: textCell<AgentMemory>((record) => sourceTypeLabel(record.sourceType)),
  patternValue: textCell<AgentMemory>((record) => truncateValue(record.patternValue), undefined, {
    color: 'rgba(0, 0, 0, 0.65)',
    wordBreak: 'break-all',
  }),
  confidence: textCell<AgentMemory>((record) => formatConfidence(record.confidence)),
  updatedAt: displayCell<AgentMemory>((record) => record.updatedAt, 'datetime'),
}

// 下拉框变化立即查询；关键词等待搜索事件，避免输入过程中频繁请求
function handleFilterChange(name: keyof MemoryFilterState): void {
  if (name === 'keyword') {
    return
  }
  void search()
}

// 判断表格行记录是否为记忆模型
function isAgentMemory(value: unknown): value is AgentMemory {
  if (typeof value !== 'object' || value === null) {
    return false
  }
  const record = value as Record<string, unknown>
  return typeof record.id === 'string' && typeof record.memoryType === 'string' && typeof record.hitCount === 'number'
}

// 表格行经类型守卫收敛为记忆模型后打开详情
function handleOpenDetail(record: Record<string, unknown>): void {
  if (!isAgentMemory(record)) {
    return
  }
  openDetail(record)
}
</script>

<template>
  <div class="page">
    <PageHeader
        description="长期记忆按来源类型与模式键去重累计命中次数，并会被语义召回注入摘要、风险评估与用例生成"
        title="Agent 记忆"
    />

    <SectionCard class="panel">
      <FilterBar
          :fields="MEMORY_FILTER_FIELDS"
          :model="filters"
          :show-reset-icon="false"
          :show-search="false"
          @change="handleFilterChange"
          @reset="reset"
          @search="search"
      />

      <DataTable
          :cell-renderers="cellRenderers"
          :columns="MEMORY_COLUMNS"
          :data-source="memories"
          :loading="loading"
          :pagination="pagination"
          :scroll="{x: 980}"
          @change="handleTableChange"
      >
        <template #bodyCell="{column, record}">
          <template v-if="column.key === 'action'">
            <ActionButton
                v-if="authStore.hasPermission(PERM_MEMORY_DETAIL)"
                :show-icon="false"
                action="default"
                size="small"
                text="详情"
                type="link"
                @click="handleOpenDetail(record)"
            />
          </template>
        </template>
      </DataTable>
    </SectionCard>

    <MemoryDetailModal v-model:open="detailVisible" :memory="detailMemory"/>
  </div>
</template>

<style scoped>
.page {
  padding: 20px;
}

.panel {
  border-radius: 12px;
}
</style>
