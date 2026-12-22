<!--
  风险评估面板
  职责：编排风险筛选栏、评估卡片列表与服务端分页；表单桥接下沉 useRiskAssessmentFilter，
  单条卡片与风险因素由 assessment 子组件渲染

  @Author ByDWL
-->
<script lang="ts" setup>
import RiskAssessmentCard from './assessment/RiskAssessmentCard.vue'
import {useRiskAssessmentFilter} from '../useRiskAssessment'

const props = defineProps<{
  // 风险评估列表
  assessments: RiskAssessment[]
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
  // 仓库选项
  repoOptions: SelectOption<Id>[]
}>()

const emit = defineEmits<{
  search: []
  reset: []
  'page-change': [page: number, pageSize: number]
  retry: []
}>()

function handlePageChange(page: number, pageSize: number): void {
  emit('page-change', page, pageSize)
}

const repoId = defineModel<Id | undefined>('repoId', {default: undefined})
const branch = defineModel<string>('branch', {default: ''})
const riskLevel = defineModel<'all' | RiskLevel>('riskLevel', {default: FILTER_ALL_VALUE})

// 筛选表单状态与字段下沉到 risk/useRiskAssessment
const {filterModel, filterFields} = useRiskAssessmentFilter({repoId, branch, riskLevel}, () => props.repoOptions)
</script>

<template>
  <SectionCard class="panel-card">
    <div class="section-title">
      <span>风险评估</span>
      <span class="text-muted">共 {{ total }} 条</span>
    </div>

    <FilterBar
        :fields="filterFields"
        :model="filterModel"
        :show-search-icon="false"
        search-text="查询"
        search-type="primary"
        @reset="emit('reset')"
        @search="emit('search')"
    />

    <a-spin :spinning="loading">
      <a-alert v-if="error" message="风险评估加载失败" show-icon type="error">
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

      <a-empty v-else-if="assessments.length === 0" description="暂无风险评估数据"/>

      <div v-else class="risk-list">
        <RiskAssessmentCard v-for="item in assessments" :key="item.analysisId" :item="item"/>
      </div>

      <TablePagination
          v-if="total > 0"
          :current="page"
          :page-size="pageSize"
          :total="total"
          show-less-items
          size="small"
          @change="handlePageChange"
      />
    </a-spin>
  </SectionCard>
</template>

<style scoped>
.panel-card {
  border-radius: 10px;
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.risk-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
</style>
