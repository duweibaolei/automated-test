<!--
  任务列表面板
  职责：渲染任务筛选、概览统计、任务卡片列表与分页

  @Author ByDWL
-->
<script lang="ts" setup>
import type {TaskFilter} from '../config'
import {buildTaskOverviewCards, TASK_FILTER_OPTIONS} from '../config'

const props = defineProps<{
  // 当前页任务
  tasks: TaskListItem[]
  // 筛选后总数
  total: number
  // 当前筛选
  filter: TaskFilter
  // 当前页
  page: number
  // 每页条数
  pageSize: number
  // 任务概览
  overview: TaskOverview
  // 加载中
  loading?: boolean
  // 加载失败提示
  errorMessage?: string
}>()

const emit = defineEmits<{
  'update:filter': [value: TaskFilter]
  'update:page': [page: number]
  'pause-task': [task: TaskListItem]
  'resume-task': [task: TaskListItem]
  'stop-task': [task: TaskListItem]
  'run-task': [task: TaskListItem]
  'edit-task': [task: TaskListItem]
  'remove-task': [task: TaskListItem]
  'view-report': [task: TaskListItem]
  'rerun-task': [task: TaskListItem]
  'rerun-failed': [task: TaskListItem]
  'open-steps': [task: TaskListItem]
}>()

const cards = computed(() => buildTaskOverviewCards(props.overview))

const filter = computed<TaskFilter>({
  get: () => props.filter,
  set: (value) => emit('update:filter', value),
})

const currentPage = computed<number>({
  get: () => props.page,
  set: (page) => emit('update:page', page),
})

function showTotalLabel(total: number): string {
  return `共 ${total} 条`
}
</script>

<template>
  <div>
    <PageToolbar>
      <template #left>
        <RadioFilterBar v-model="filter" :options="TASK_FILTER_OPTIONS"/>
      </template>
      <template #right>
        <span class="text-muted">共 {{ total }} 个任务</span>
      </template>
    </PageToolbar>

    <StatGrid :cards="cards"/>

    <div class="task-list">
      <a-spin :spinning="loading">
        <TaskCard
            v-for="task in tasks"
            :key="task.id"
            :task="task"
            @edit="emit('edit-task', task)"
            @pause="emit('pause-task', task)"
            @remove="emit('remove-task', task)"
            @rerun="emit('rerun-task', task)"
            @resume="emit('resume-task', task)"
            @run="emit('run-task', task)"
            @stop="emit('stop-task', task)"
            @view-report="emit('view-report', task)"
            @rerun-failed="emit('rerun-failed', task)"
            @open-steps="emit('open-steps', task)"
        />

        <a-empty v-if="tasks.length === 0 && !loading" :description="errorMessage || '没有符合条件的任务'"/>
      </a-spin>

      <TablePagination
          v-model:current="currentPage"
          :page-size="pageSize"
          :show-total="showTotalLabel"
          :total="total"
          spacing="small"
      />
    </div>
  </div>
</template>

<style scoped>
.task-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
</style>
