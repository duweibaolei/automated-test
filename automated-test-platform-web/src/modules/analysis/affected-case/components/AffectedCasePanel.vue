<!--
  受影响用例面板
  职责：渲染当前分析的受影响用例，承载影响类型、处理状态筛选与服务端分页

  @Author ByDWL
-->
<script lang="ts" setup>
import {COLOR_PRIMARY} from '@/constants/theme'

defineProps<{
  // 受影响用例
  cases: AffectedCase[]
  // 加载中
  loading: boolean
  // 加载失败
  error: boolean
  // 总数
  total: number
  // 当前页码
  page: number
  // 每页条数
  pageSize: number
  // 是否已选择分析
  selected: boolean
  // 当前分析编号
  analysisNo?: string
}>()

const emit = defineEmits<{
  'page-change': [page: number, pageSize: number]
  retry: []
}>()

function handlePageChange(page: number, pageSize: number): void {
  emit('page-change', page, pageSize)
}

const affectedType = defineModel<'all' | AffectedType>('affectedType', {default: FILTER_ALL_VALUE})
const handlingStatus = defineModel<'all' | HandlingStatus>('handlingStatus', {default: FILTER_ALL_VALUE})

// SchemaForm 直接写字段，通过访问器同步原有两个 v-model
const filterModel: AffectedCaseFilterState = {
  get affectedType() {
    return affectedType.value
  },
  set affectedType(value) {
    affectedType.value = value
  },
  get handlingStatus() {
    return handlingStatus.value
  },
  set handlingStatus(value) {
    handlingStatus.value = value
  },
}

const cellRenderers = {
  caseNo: textCell<AffectedCase>((record) => formatNullableText(record.caseNo), 'mono', {
    fontWeight: 600,
    color: COLOR_PRIMARY,
  }),
  caseName: textCell<AffectedCase>((record) => formatNullableText(record.caseName)),
  moduleName: textCell<AffectedCase>((record) => formatNullableText(record.moduleName)),
  priority: statusCell<AffectedCase>((record) => metaOfOrUnknown(CASE_PRIORITY_META, record.priority)),
  caseStatus: statusCell<AffectedCase>((record) => metaOfOrUnknown(CASE_STATUS_META, record.caseStatus)),
  affectedType: statusCell<AffectedCase>((record) => metaOfOrUnknown(AFFECTED_TYPE_META, record.affectedType)),
  handlingStatus: statusCell<AffectedCase>((record) => metaOfOrUnknown(HANDLING_STATUS_META, record.handlingStatus)),
  automationStatus: statusCell<AffectedCase>((record) =>
      metaOfOrUnknown(AUTOMATION_STATUS_META, record.automationStatus),
  ),
  recommendedAction: statusCell<AffectedCase>((record) =>
      metaOfOrUnknown(RECOMMENDED_ACTION_META, record.recommendedAction),
  ),
}
</script>

<template>
  <SectionCard class="panel-card">
    <div class="section-title">
      <span>受影响用例 — {{ formatNullableText(analysisNo) }}</span>
      <span class="text-muted">共 {{ total }} 条</span>
    </div>

    <a-empty v-if="!selected" description="请选择左侧分析记录查看受影响用例"/>

    <template v-else>
      <FilterBar
          :fields="AFFECTED_CASE_FILTER_FIELDS"
          :model="filterModel"
          :show-reset="false"
          :show-search="false"
          class="case-filters"
      />

      <a-spin :spinning="loading">
        <a-alert v-if="error" message="受影响用例加载失败" show-icon type="error">
          <template #description>
            <ActionButton
                :show-icon="false"
                action="refresh"
                size="small"
                text="重新加载"
                type="link"
                @click="emit('retry')"
            />
          </template>
        </a-alert>

        <a-empty v-else-if="cases.length === 0" description="暂无受影响用例"/>

        <template v-else>
          <DataTable
              :cell-renderers="cellRenderers"
              :columns="AFFECTED_CASE_COLUMNS"
              :data-source="cases"
              :scroll="{x: 1050}"
              row-key="relationId"
              size="small"
          />

          <TablePagination
              v-if="total > 0"
              :current="page"
              :page-size="pageSize"
              :total="total"
              show-less-items
              size="small"
              @change="handlePageChange"
          />
        </template>
      </a-spin>
    </template>
  </SectionCard>
</template>

<style scoped>
.panel-card {
  min-height: 420px;
  border-radius: 10px;
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.case-filters {
  margin-bottom: 12px;
}

/* 清除内联表单项默认右外边距，保留筛选容器原有 8px 间距 */
.case-filters :deep(.ant-form-item) {
  margin-inline-end: 0;
}
</style>
