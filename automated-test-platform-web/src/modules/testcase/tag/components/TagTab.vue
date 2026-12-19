<!--
  标签管理页签

  @Author ByDWL
-->
<script lang="ts" setup>
import {TAG_COLUMNS} from '../config'

const cellRenderers = {
  tagName: tagCell<CaseTag>(
      (record) => record.tagName,
      (record) => TAG_COLOR_MAP[record.tagColor] || 'blue',
  ),
  createdAt: displayCell<CaseTag>((record) => record.createdAt, 'datetime'),
}

defineProps<{
  // 标签列表
  tags: CaseTag[]
  // 加载状态
  loading?: boolean
}>()

const emit = defineEmits<{
  create: []
  edit: [record: CaseTag]
  delete: [record: CaseTag]
  'batch-bind': []
}>()

// 打开批量绑定弹窗
function batchBind(): void {
  emit('batch-bind')
}

// 表格插槽中的行记录为通用对象，此处收敛为标签类型
function onEdit(record: unknown): void {
  emit('edit', record as CaseTag)
}

function onDelete(record: unknown): void {
  emit('delete', record as CaseTag)
}
</script>

<template>
  <div>
    <SectionCard class="entity-card">
      <PageToolbar>
        <template #left>
          <a-tag v-for="tag in tags" :key="tag.id" :color="TAG_COLOR_MAP[tag.tagColor] || 'blue'">
            # {{ tag.tagName }}
          </a-tag>
          <span v-if="!tags.length" class="text-muted">暂无标签</span>
        </template>
        <template #right>
          <ActionButton action="default" text="批量绑定" @click="batchBind">
            <template #icon>
              <LinkOutlined/>
            </template>
          </ActionButton>
          <ActionButton action="create" text="新增标签" @click="emit('create')"/>
        </template>
      </PageToolbar>

      <DataTable :cell-renderers="cellRenderers" :columns="TAG_COLUMNS" :data-source="tags" :loading="loading">
        <template #bodyCell="{column, record}">
          <template v-if="column.key === 'action'">
            <ActionButton
                :show-icon="false"
                action="edit"
                size="small"
                type="link"
                @click="onEdit(record)"
            />
            <DeleteAction
                cancel-text="取消"
                ok-text="删除"
                title="确认删除该标签？"
                @confirm="onDelete(record)"
            />
          </template>
        </template>
      </DataTable>
    </SectionCard>
  </div>
</template>
