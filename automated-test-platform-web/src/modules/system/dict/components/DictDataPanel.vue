<!--
  字典数据面板

  渲染选中字典类型下的数据项表格与删除入口
  @Author ByDWL
-->
<script lang="ts" setup>
const cellRenderers = {
  dictValue: textCell<DictDataItem>((record) => record.dictValue, 'mono'),
  status: statusCell<DictDataItem>((record) => enableStatusMeta(record.status)),
  remark: displayCell<DictDataItem>((record) => record.remark, 'text', '—', 'text-muted'),
}

defineProps<{
  // 选中的字典类型详情
  selectedType: DictTypeItem | null
  // 选中类型名称
  selectedTypeName: string
  // 是否可新增数据项
  canCreate: boolean
  // 加载中
  loading: boolean
}>()

const emit = defineEmits<{
  create: []
  remove: [item: DictDataItem]
}>()
</script>

<template>
  <SectionCard class="data-panel">
    <template #title>
      <span>字典数据</span>
      <a-tag class="title-tag" color="blue">{{ selectedTypeName }}</a-tag>
      <span v-if="selectedType" class="mono text-muted type-code-inline">
                {{ selectedType.dictType }}
            </span>
    </template>
    <template #extra>
      <ActionButton
          :disabled="!canCreate"
          action="create"
          size="small"
          text="新增数据项"
          @click="emit('create')"
      />
    </template>

    <a-spin :spinning="loading">
      <DataTable
          v-if="selectedType"
          :cell-renderers="cellRenderers"
          :columns="DICT_DATA_TABLE_COLUMNS"
          :data-source="selectedType.dataList ?? []"
          empty-description="该字典类型下暂无数据项"
      >
        <template #bodyCell="{column, record}">
          <template v-if="column.key === 'action'">
            <DeleteAction
                show-icon
                title="确认删除该字典数据？"
                @confirm="emit('remove', record as DictDataItem)"
            />
          </template>
        </template>
      </DataTable>
      <a-empty v-else description="请从左侧选择字典类型"/>
    </a-spin>
  </SectionCard>
</template>

<style scoped>
.title-tag {
  margin-inline-start: 8px;
}

.type-code-inline {
  margin-inline-start: 8px;
  font-size: 12px;
}
</style>
