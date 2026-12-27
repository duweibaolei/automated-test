<!--
  用例列表面板

  @Author ByDWL
-->
<script lang="ts" setup>
import {healthColor, healthStatus, TEST_CASE_COLUMNS} from '../config'

const cellRenderers = {
  source: statusCell<TestCase>((record) => metaOf(CASE_SOURCE_META, record.source)),
  priority: statusCell<TestCase>((record) => metaOf(CASE_PRIORITY_META, record.priority)),
}

const props = defineProps<{
  // 当前页用例
  cases: TestCase[]
  // 当前选中的用例 ID
  selectedId: Id | null
  // 搜索关键词
  keyword: string
  // 自动化状态筛选
  automationStatus: string
  // 当前页
  page: number
  // 每页条数
  pageSize: number
  // 总数
  total: number
  // 列表加载中
  loading?: boolean
}>()

const emit = defineEmits<{
  'update:keyword': [value: string]
  'update:automationStatus': [value: string]
  'update:page': [value: number]
  select: [id: Id]
  'edit-case': [item: TestCase]
  'remove-case': [item: TestCase]
}>()

const keyword = computed<string>({
  get: () => props.keyword,
  set: (value) => emit('update:keyword', value),
})

const automationStatus = computed<string>({
  get: () => props.automationStatus,
  set: (value) => emit('update:automationStatus', value || ''),
})

// FilterBar 直接读写原筛选计算属性，保持既有更新事件与自动查询时机
const filterModel = reactive<CaseListFilterState>({
  get keyword() {
    return keyword.value
  },
  set keyword(value: string) {
    keyword.value = value
  },
  get automationStatus() {
    return automationStatus.value
  },
  set automationStatus(value: string) {
    automationStatus.value = value
  },
})

const page = computed<number>({
  get: () => props.page,
  set: (value) => emit('update:page', value),
})

const pageCount = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)))

function rowClassName(record: TestCase): string {
  return record.id === props.selectedId ? 'row-active' : 'case-row'
}

// 点击整行即可选中；编号/名称链接与操作按钮自身处理点击，避免重复触发或误选中
function handleRowClick(record: unknown, event: MouseEvent): void {
  const target = event.target as HTMLElement | null
  if (target?.closest('a, button, input, .ant-select, .ant-pagination')) {
    return
  }
  emit('select', (record as TestCase).id)
}

function badgeStatus(record: TestCase): 'success' | 'warning' | 'default' {
  const color = metaOf(CASE_STATUS_META, record.status).color
  if (color === 'success') {
    return 'success'
  }
  return color === 'warning' ? 'warning' : 'default'
}
</script>

<template>
  <SectionCard class="panel-card">
    <PageToolbar>
      <template #left>
        <span class="section-title" style="margin-bottom: 0">测试用例列表</span>
        <span class="text-muted">共 {{ total }} 条</span>
      </template>
      <template #right>
        <FilterBar
            :fields="CASE_LIST_FILTER_FIELDS"
            :model="filterModel"
            :show-reset="false"
            :show-search="false"
            compact
        />
      </template>
    </PageToolbar>

    <DataTable
        :cell-renderers="cellRenderers"
        :columns="TEST_CASE_COLUMNS"
        :custom-row="(record: TestCase) => ({onClick: (event: MouseEvent) => handleRowClick(record, event)})"
        :data-source="cases"
        :loading="loading"
        :row-class-name="rowClassName"
        :scroll="{x: 980}"
    >
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'caseNo'">
          <a class="mono case-link" @click="emit('select', record.id)">{{ record.caseNo }}</a>
        </template>
        <template v-else-if="column.key === 'caseName'">
          <a class="case-link" @click="emit('select', record.id)">{{ record.caseName }}</a>
        </template>
        <template v-else-if="column.key === 'healthScore'">
          <a-progress
              :percent="record.healthScore"
              :show-info="false"
              :status="healthStatus(record.healthScore)"
              :stroke-color="healthColor(record.healthScore)"
              size="small"
          />
          <span class="health-text">{{ record.healthScore }}%</span>
        </template>
        <template v-else-if="column.key === 'status'">
          <a-badge
              :status="badgeStatus(record as TestCase)"
              :text="metaOf(CASE_STATUS_META, record.status).label"
          />
          <a-tag v-if="record.affected" class="affected-tag" color="orange">受影响</a-tag>
        </template>
        <template v-else-if="column.key === 'bindings'">
          <div class="binding-cell">
            <a-tag
                v-for="tag in (record as TestCase).tags || []"
                :key="`tag-${tag.id}`"
                :color="TAG_COLOR_MAP[tag.tagColor] || 'blue'"
            >
              {{ tag.tagName }}
            </a-tag>
            <a-tag v-for="link in (record as TestCase).links || []" :key="`link-${link.id}`" color="cyan">
              {{ link.linkName }}
            </a-tag>
            <span
                v-if="!(record as TestCase).tags?.length && !(record as TestCase).links?.length"
                class="text-muted"
            >
                            -
                        </span>
          </div>
        </template>
        <template v-else-if="column.key === 'action'">
          <ActionButton
              :show-icon="false"
              action="default"
              size="small"
              text="编辑"
              type="link"
              @click="emit('edit-case', record as TestCase)"
          />
          <ActionButton
              :show-icon="false"
              action="default"
              danger
              size="small"
              text="删除"
              type="link"
              @click="emit('remove-case', record as TestCase)"
          />
        </template>
      </template>
    </DataTable>

    <div class="table-footer">
      <span class="text-muted">共 {{ total }} 条 · 第 {{ page }}/{{ pageCount }} 页</span>
      <TablePagination
          v-model:current="page"
          :page-size="pageSize"
          :show-size-changer="false"
          :total="total"
          size="small"
          spacing="none"
      />
    </div>
  </SectionCard>
</template>

<style scoped>
.panel-card {
  border-radius: 10px;
}

.table-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}

.case-link {
  color: inherit;
}

.case-link:hover {
  color: #2563eb;
}

.health-text {
  margin-left: 6px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.55);
}

.affected-tag {
  margin-left: 6px;
}

.binding-cell {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.binding-cell :deep(.ant-tag) {
  margin-inline-end: 0;
}

:deep(.case-row) {
  cursor: pointer;
}
:deep(.row-active) {
  background: #f0f6ff;
}
</style>
