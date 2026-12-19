<!--
  字典类型列表面板

  渲染字典类型列表、选中态、编辑/删除入口与分页
  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 字典类型列表
  types: DictTypeItem[]
  // 选中类型 ID
  selectedId: Id | null
  // 总条数
  total: number
  // 当前页
  page: number
  // 每页条数
  pageSize: number
  // 加载中
  loading: boolean
}>()

const emit = defineEmits<{
  select: [item: DictTypeItem]
  edit: [item: DictTypeItem]
  remove: [item: DictTypeItem]
  'update:page': [page: number]
}>()

function handlePageChange(page: number): void {
  emit('update:page', page)
}
</script>

<template>
  <SectionCard class="type-panel">
    <template #title>
      <span>字典类型</span>
      <a-tag class="title-tag">{{ total }}</a-tag>
    </template>

    <a-spin :spinning="loading">
      <div class="type-list">
        <div
            v-for="item in types"
            :key="item.id"
            :class="{'type-item--active': selectedId === item.id}"
            class="type-item"
            @click="emit('select', item)"
        >
          <div class="type-item__head">
            <span class="type-name">{{ item.dictName }}</span>
            <StatusTag :meta="enableStatusMeta(item.status)"/>
          </div>
          <div class="mono type-code">{{ item.dictType }}</div>
          <div class="type-item__footer">
            <DisplayValue :value="item.remark" class="text-muted" empty-text="暂无备注"/>
            <div class="type-actions" @click.stop>
              <ActionButton
                  action="edit"
                  icon-only
                  size="small"
                  type="link"
                  @click="emit('edit', item)"
              />
              <DeleteAction
                  icon-only
                  show-icon
                  title="确认删除该字典类型？（逻辑删除）"
                  @confirm="emit('remove', item)"
              />
            </div>
          </div>
        </div>
        <a-empty v-if="!loading && types.length === 0" description="暂无字典类型"/>
      </div>
    </a-spin>

    <TablePagination
        :current="page"
        :page-size="pageSize"
        :total="total"
        size="small"
        spacing="compact"
        @change="handlePageChange"
    />
  </SectionCard>
</template>

<style scoped>
.type-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: 480px;
  overflow-y: auto;
}

.type-item {
  padding: 10px 12px;
  border: 1px solid #eef0f4;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s,
  box-shadow 0.2s;
}

.type-item:hover {
  border-color: #bfdbfe;
}

.type-item--active {
  border-color: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.12);
}

.type-item__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.type-name {
  font-weight: 600;
  color: #0f172a;
}

.type-code {
  margin-top: 2px;
  font-size: 12px;
  color: #64748b;
}

.type-item__footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 4px;
  font-size: 12px;
}

.type-actions {
  display: flex;
  gap: 2px;
}

.title-tag {
  margin-inline-start: 8px;
}
</style>
