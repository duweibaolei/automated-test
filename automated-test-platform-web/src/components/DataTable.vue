<!--
  数据表格
  职责：统一表格默认值，完整透传 Ant Design Table 的属性、事件与插槽；
       不内置请求、分页查询和业务单元格渲染

  @Author ByDWL
-->

<script generic="RecordType extends object = Record<string, unknown>" lang="ts" setup>
import type {TableProps} from 'ant-design-vue'
import type {FunctionalComponent} from 'vue'
import {computed, useSlots} from 'vue'
import type {TableCellRenderer} from './tableCells'

const props = withDefaults(
    defineProps<{
      // 列配置
      columns: NonNullable<TableProps<RecordType>['columns']>
      // 行数据
      dataSource?: TableProps<RecordType>['dataSource']
      // 加载状态
      loading?: TableProps<RecordType>['loading']
      // 分页配置，默认不分页
      pagination?: TableProps<RecordType>['pagination']
      // 行键，默认取 id
      rowKey?: TableProps<RecordType>['rowKey']
      // 表格尺寸
      size?: TableProps<RecordType>['size']
      // 横向或纵向滚动配置
      scroll?: TableProps<RecordType>['scroll']
      // 统一空态文案；不传时保留 Ant Design 或 emptyText 插槽的原有行为
      emptyDescription?: string
      // 按列 key 配置纯展示渲染器，由表格统一分发；行操作仍可用 bodyCell
      cellRenderers?: Record<string, TableCellRenderer<RecordType>>
    }>(),
    {
      dataSource: undefined,
      loading: false,
      pagination: false,
      rowKey: 'id',
      size: 'middle',
      scroll: undefined,
      emptyDescription: undefined,
      cellRenderers: undefined,
    },
)

defineOptions({inheritAttrs: false})

const slots = useSlots()
// bodyCell 由下方统一入口分发，避免同一插槽被重复转发
const forwardedSlotNames = computed(() => Object.keys(slots).filter((name) => name !== 'bodyCell'))

const CellContent: FunctionalComponent<{
  renderer: TableCellRenderer<RecordType>
  record: RecordType
}> = (cellProps) => cellProps.renderer(cellProps.record)

function rendererOf(column: unknown): TableCellRenderer<RecordType> | undefined {
  const key = (column as { key?: string | number } | undefined)?.key
  return key ? props.cellRenderers?.[String(key)] : undefined
}
</script>

<template>
  <a-table
      :columns="columns"
      :data-source="dataSource"
      :loading="loading"
      :pagination="pagination"
      :row-key="rowKey"
      :scroll="scroll"
      :size="size"
      v-bind="$attrs"
  >
    <template v-for="name in forwardedSlotNames" #[name]="slotData">
      <slot :name="name" v-bind="slotData ?? {}"/>
    </template>
    <template v-if="$slots.bodyCell || cellRenderers" #bodyCell="slotData">
      <CellContent
          v-if="rendererOf(slotData.column)"
          :record="slotData.record as RecordType"
          :renderer="rendererOf(slotData.column)!"
      />
      <slot v-else-if="$slots.bodyCell" name="bodyCell" v-bind="slotData"/>
      <!-- 列自带 customRender 时交给 Ant Design 回退，避免原始 text 覆盖渲染结果 -->
      <template v-else-if="!slotData.column?.customRender">{{ slotData.text }}</template>
    </template>
    <template v-if="emptyDescription && !$slots.emptyText" #emptyText>
      <a-empty :description="emptyDescription"/>
    </template>
  </a-table>
</template>
