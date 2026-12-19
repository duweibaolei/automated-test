<!--
  页面元素对象库页签

  @Author ByDWL
-->
<script lang="ts" setup>
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'
import {ELEMENT_LIBRARY_COLUMNS} from '../config'

const cellRenderers = {
  elementCode: textCell<PageElement>((record) => record.elementCode, 'mono'),
  locator: textCell<PageElement>((record) => `${record.locatorType}=${record.locatorValue}`, 'mono'),
  backupLocator: (record: PageElement) =>
      record.backupLocatorType
          ? h('span', {class: 'mono text-secondary'}, `${record.backupLocatorType}=${record.backupLocatorValue}`)
          : h('span', {class: 'text-muted'}, '—'),
  source: statusCell<PageElement>((record) => metaOf(CASE_SOURCE_META, record.source)),
  status: badgeCell<PageElement>(
      (record) => (record.status === NUMERIC_FLAG_TRUE ? 'success' : 'default'),
      (record) => (record.status === NUMERIC_FLAG_TRUE ? '启用' : '已停用'),
  ),
}

defineProps<{
  // 元素列表
  elements: PageElement[]
  // 加载状态
  loading?: boolean
}>()

const emit = defineEmits<{
  create: []
  edit: [record: PageElement]
  delete: [record: PageElement]
}>()

// 表格插槽中的行记录为通用对象，此处收敛为元素类型
function onEdit(record: unknown): void {
  emit('edit', record as PageElement)
}

function onDelete(record: unknown): void {
  emit('delete', record as PageElement)
}
</script>

<template>
  <SectionCard class="entity-card">
    <PageToolbar>
      <template #left>
        <span class="text-muted">共 {{ elements.length }} 个元素</span>
      </template>
      <template #right>
        <ActionButton action="create" text="新增元素" @click="emit('create')"/>
      </template>
    </PageToolbar>

    <DataTable
        :cell-renderers="cellRenderers"
        :columns="ELEMENT_LIBRARY_COLUMNS"
        :data-source="elements"
        :loading="loading"
        :scroll="{x: 1200}"
    >
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'action'">
          <ActionButton :show-icon="false" action="edit" size="small" type="link" @click="onEdit(record)"/>
          <DeleteAction
              cancel-text="取消"
              ok-text="删除"
              title="确认删除该元素？"
              @confirm="onDelete(record)"
          />
        </template>
      </template>
    </DataTable>

    <div class="table-footer">
      <span class="text-muted">共 {{ elements.length }} 个元素</span>
      <TablePagination :page-size="5" :total="elements.length" show-less-items size="small" spacing="none"/>
    </div>
  </SectionCard>
</template>

<style scoped>
.table-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}
</style>
