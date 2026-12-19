<!--
  测试数据集管理页签

  @Author ByDWL
-->
<script lang="ts" setup>
import {DATA_SET_COLUMNS} from '../config'

const cellRenderers = {
  source: statusCell<TestDataSet>((record) => metaOf(CASE_SOURCE_META, record.source)),
  updatedAt: displayCell<TestDataSet>((record) => record.updatedAt, 'datetime'),
}

const props = defineProps<{
  // 数据集列表
  dataSets: TestDataSet[]
  // 加载状态
  loading?: boolean
}>()

const emit = defineEmits<{
  create: []
  edit: [record: TestDataSet]
  delete: [record: TestDataSet]
}>()

// 导出当前数据集列表为 JSON 文件
function exportData(): void {
  if (!props.dataSets.length) {
    message.info('暂无可导出的数据集')
    return
  }
  const blob = new Blob([JSON.stringify(props.dataSets, null, 2)], {
    type: 'application/json;charset=utf-8',
  })
  downloadBlob(blob, `test-data-sets-${Date.now()}.json`)
  message.success(`已导出 ${props.dataSets.length} 个数据集`)
}

// 数据预览，content 为后端解析后的对象
function previewContent(content: Record<string, unknown>): string {
  return JSON.stringify(content)
}

// 表格插槽中的行记录为通用对象，此处收敛为数据集类型
function onEdit(record: unknown): void {
  emit('edit', record as TestDataSet)
}

function onDelete(record: unknown): void {
  emit('delete', record as TestDataSet)
}
</script>

<template>
  <SectionCard class="entity-card">
    <PageToolbar>
      <template #left>
        <span class="text-muted">共 {{ dataSets.length }} 个数据集</span>
      </template>
      <template #right>
        <ActionButton action="export" text="导出" @click="exportData"/>
        <ActionButton action="create" text="新增数据集" @click="emit('create')"/>
      </template>
    </PageToolbar>

    <DataTable
        :cell-renderers="cellRenderers"
        :columns="DATA_SET_COLUMNS"
        :data-source="dataSets"
        :loading="loading"
    >
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'preview'">
          <pre class="json-preview">{{ previewContent(record.content) }}</pre>
        </template>
        <template v-else-if="column.key === 'action'">
          <ActionButton :show-icon="false" action="edit" size="small" type="link" @click="onEdit(record)"/>
          <DeleteAction
              cancel-text="取消"
              ok-text="删除"
              title="确认删除该数据集？"
              @confirm="onDelete(record)"
          />
        </template>
      </template>
    </DataTable>
  </SectionCard>
</template>

<style scoped>
.json-preview {
  max-width: 520px;
  padding: 6px 10px;
  margin: 0;
  overflow-x: auto;
  font-family: 'SFMono-Regular', Consolas, monospace;
  font-size: 12px;
  color: #334155;
  white-space: pre-wrap;
  background: #f8fafc;
  border-radius: 6px;
}
</style>
