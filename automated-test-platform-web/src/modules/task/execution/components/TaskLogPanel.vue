<!--
  执行日志面板
  职责：展示当前选中任务的执行步骤结果与实时过程日志

  @Author ByDWL
-->
<script lang="ts" setup>
import {ASSERT_RESULT, LOG_FILTER, TASK_LOG_LEVEL} from '@/constants/status'
import type {LogFilter} from '../config'
import {assertTypeLabel, LOG_FILTER_OPTIONS, stepResultMeta} from '../config'

const props = defineProps<{
  // 当前选中任务
  task?: TaskListItem | null
  // 当前执行记录
  execution?: TaskExecution | null
  // 步骤结果
  steps: ExecutionStepResult[]
  // 实时过程日志
  logs: ExecutionLog[]
  // 结果筛选
  filter: LogFilter
  // 加载中
  loading?: boolean
}>()

const emit = defineEmits<{
  'update:filter': [value: LogFilter]
}>()

const filter = computed<LogFilter>({
  get: () => props.filter,
  set: (value) => emit('update:filter', value),
})

// 日志级别筛选项
const LEVEL_OPTIONS = [
  {label: '全部', value: FILTER_ALL_VALUE},
  {label: 'INFO', value: TASK_LOG_LEVEL.INFO},
  {label: 'WARN', value: TASK_LOG_LEVEL.WARN},
  {label: 'ERROR', value: TASK_LOG_LEVEL.ERROR},
]

// 日志级别样式
const LEVEL_META: Record<string, { color: string; label: string }> = {
  info: {color: 'blue', label: 'INFO'},
  warn: {color: 'orange', label: 'WARN'},
  error: {color: 'red', label: 'ERROR'},
}

const levelFilter = ref<string>(FILTER_ALL_VALUE)
const autoScroll = ref(true)
const logBox = ref<HTMLElement | null>(null)

const visibleLogs = computed(() => {
  if (levelFilter.value === FILTER_ALL_VALUE) {
    return props.logs
  }
  return props.logs.filter((entry) => entry.level === levelFilter.value)
})

function levelMeta(level: string): { color: string; label: string } {
  return LEVEL_META[level] ?? {color: 'default', label: level.toUpperCase()}
}

watch(
    () => props.logs.length,
    async () => {
      if (!autoScroll.value) {
        return
      }
      await nextTick()
      if (logBox.value) {
        logBox.value.scrollTop = logBox.value.scrollHeight
      }
    },
)

const visibleSteps = computed(() => {
  if (props.filter === FILTER_ALL_VALUE) {
    return props.steps
  }
  const target = props.filter === LOG_FILTER.PASS ? ASSERT_RESULT.PASS : ASSERT_RESULT.FAIL
  return props.steps.filter((step) => step.assertResult === target)
})

const subtitle = computed(() => {
  if (!props.task) {
    return '未选择任务'
  }
  const execution = props.execution ? `执行 #${props.execution.id}` : '暂无执行记录'
  return `${props.task.taskNo} · ${execution}`
})
</script>

<template>
  <SectionCard class="log-panel">
    <div class="log-head">
      <div>
        <div class="log-title">执行步骤</div>
        <a-badge :text="subtitle" status="default"/>
      </div>
    </div>
    <div class="log-filter">
      <RadioFilterBar v-model="filter" :options="LOG_FILTER_OPTIONS" size="small"/>
    </div>
    <a-spin :spinning="loading">
      <div class="log-body">
        <div v-for="step in visibleSteps" :key="step.id" class="log-row">
          <span class="mono log-time">#{{ step.stepOrder }}</span>
          <a-tag :color="stepResultMeta(step.assertResult).color" class="log-level">
            {{ stepResultMeta(step.assertResult).label }}
          </a-tag>
          <span class="log-content">
                        <span>{{ metaOf(ACTION_TYPE_META, step.actionType as ActionType).label }}</span>
                        <span v-if="step.assertType" class="log-detail"> · {{ assertTypeLabel(step.assertType) }}</span>
                        <span v-if="step.actualValue" class="log-detail"> · 实际值 {{ step.actualValue }}</span>
                        <span v-if="step.errorMessage" class="log-error"> · {{ step.errorMessage }}</span>
                    </span>
        </div>
        <a-empty v-if="visibleSteps.length === 0 && !loading" description="暂无执行结果，等待节点执行"/>
      </div>
    </a-spin>

    <div class="log-subtitle">实时日志</div>
    <div class="log-toolbar">
      <a-radio-group v-model:value="levelFilter" :options="LEVEL_OPTIONS" option-type="button" size="small"/>
      <a-checkbox v-model:checked="autoScroll">自动滚动</a-checkbox>
    </div>
    <div ref="logBox" class="log-stream">
      <div v-for="entry in visibleLogs" :key="entry.seq" class="log-line">
        <span class="mono log-time">{{ entry.time }}</span>
        <a-tag :color="levelMeta(entry.level).color" class="log-level">
          {{ levelMeta(entry.level).label }}
        </a-tag>
        <span class="log-content">{{ entry.message }}</span>
      </div>
      <a-empty v-if="visibleLogs.length === 0" description="暂无实时日志"/>
    </div>
  </SectionCard>
</template>

<style scoped>
.log-panel {
  position: sticky;
  top: 0;
  border-radius: 10px;
  background: #0f172a;
}

.log-panel :deep(.ant-card-body) {
  padding: 16px;
}

.log-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.log-title {
  font-size: 13px;
  font-weight: 600;
  color: #e2e8f0;
}

.log-filter {
  margin: 10px 0;
}

.log-body {
  max-height: 560px;
  overflow-y: auto;
  font-size: 12px;
}

.log-row {
  display: grid;
  grid-template-columns: 64px 62px minmax(0, 1fr);
  gap: 6px;
  padding: 4px 0;
  border-bottom: 1px dashed rgba(148, 163, 184, 0.16);
  color: #cbd5e1;
  line-height: 1.5;
}

.log-time {
  color: #94a3b8;
}

.log-level {
  margin-inline-end: 0;
  transform: scale(0.9);
  transform-origin: left center;
}

.log-content {
  word-break: break-all;
}

.log-detail {
  color: #94a3b8;
}

.log-error {
  color: #f87171;
}

.log-subtitle {
  margin: 14px 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: #e2e8f0;
}

.log-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}

.log-toolbar :deep(.ant-checkbox-wrapper) {
  color: #94a3b8;
  font-size: 12px;
}

.log-stream {
  max-height: 260px;
  overflow-y: auto;
  font-size: 12px;
}

.log-line {
  display: grid;
  grid-template-columns: 132px 56px minmax(0, 1fr);
  gap: 6px;
  padding: 3px 0;
  border-bottom: 1px dashed rgba(148, 163, 184, 0.16);
  color: #cbd5e1;
  line-height: 1.5;
}
</style>
