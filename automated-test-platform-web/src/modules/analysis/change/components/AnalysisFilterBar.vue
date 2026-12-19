<!--
  变更分析筛选栏
  职责：组合触发来源、仓库、分支筛选条件，展示记录总数

  @Author ByDWL
-->
<script lang="ts" setup>
import {createChangeAnalysisFilterFields} from '../config'
import type {ChangeAnalysisFilterState} from '../types'

const props = defineProps<{
  // 当前触发来源筛选值
  modelValue: AnalysisFilter
  // 当前仓库筛选值
  repoId?: Id
  // 当前分支筛选值
  branch?: string
  // 仓库选项
  repoOptions: SelectOption<Id>[]
  // 分支选项
  branchOptions: SelectOption<string>[]
  // 分支加载中
  branchLoading: boolean
  // 分支刷新中
  branchRefreshing: boolean
  // 后端返回的记录总数
  total: number
}>()

const emit = defineEmits<{
  'update:modelValue': [value: AnalysisFilter]
  'update:repoId': [value: Id | undefined]
  'update:branch': [value: string | undefined]
  'refresh-branches': []
}>()

const filterModel: ChangeAnalysisFilterState = {
  get trigger() {
    return props.modelValue
  },
  set trigger(value) {
    emit('update:modelValue', value)
  },
  get repoId() {
    return props.repoId
  },
  set repoId(value) {
    emit('update:repoId', value)
  },
  get branch() {
    return props.branch
  },
  set branch(value) {
    emit('update:branch', value)
  },
}

const fields = computed(() =>
    createChangeAnalysisFilterFields(props.repoOptions, props.branchOptions, props.branchLoading, props.repoId),
)
</script>

<template>
  <FilterBar :fields="fields" :model="filterModel" :show-reset="false" :show-search="false">
    <template #actions>
      <ActionButton
          :disabled="!repoId"
          :loading="branchRefreshing"
          action="refresh"
          icon-only
          size="small"
          tooltip="从远端刷新分支"
          @click="emit('refresh-branches')"
      />
    </template>
    <template #right>
      <span class="text-muted">共 {{ total }} 条分析记录</span>
    </template>
  </FilterBar>
</template>
