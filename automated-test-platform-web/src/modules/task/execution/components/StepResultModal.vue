<!--
  执行步骤结果弹窗
  流程：展示执行记录列表 → 选中执行记录 → 查看步骤明细 → 支持单步调试/导出/重跑失败用例

  @Author ByDWL
-->
<script lang="ts" setup>
import {LOCATOR_STRATEGY} from '@/constants/status'
import {assertTypeLabel, EXECUTION_COLUMNS, STEP_RESULT_COLUMNS, stepResultMeta} from '../config'

const props = defineProps<{
  // 是否显示
  open: boolean
  // 当前任务
  task: TaskListItem | null
  // 执行记录
  executions: TaskExecution[]
  // 当前选中的执行记录
  selectedExecutionId?: Id
  // 步骤结果
  steps: ExecutionStepResult[]
  // 结果汇总
  summary: StepResultSummary
  // 执行记录加载中
  executionsLoading?: boolean
  // 步骤加载中
  stepsLoading?: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  'select-execution': [row: TaskExecution]
  'debug-execution': [row: TaskExecution]
  'export-report': []
  'rerun-failed': []
}>()

const visible = computed<boolean>({
  get: () => props.open,
  set: (value) => emit('update:open', value),
})

const title = computed(() => `执行结果 — ${props.task?.taskNo ?? ''} · ${props.task?.taskName ?? ''}`)

// 当前选中的执行记录，用于展示截图与录像
const selectedExecution = computed<TaskExecution | null>(
    () => props.executions.find((item) => item.id === props.selectedExecutionId) ?? null,
)

function customRow(record: TaskExecution): { onClick: () => void } {
  return {
    onClick: () => emit('select-execution', record),
  }
}

// 判断表格行记录是否为执行记录
function isTaskExecution(value: unknown): value is TaskExecution {
  if (typeof value !== 'object' || value === null) {
    return false
  }
  const record = value as Record<string, unknown>
  return typeof record.id === 'string' && typeof record.taskId === 'string'
}

// 上报单步调试请求（表格 bodyCell 的 record 为宽松类型，先经类型守卫收敛为 TaskExecution）
function emitDebug(record: Record<string, unknown>): void {
  if (!isTaskExecution(record)) {
    return
  }
  emit('debug-execution', record)
}

function rowClassName(record: TaskExecution): string {
  return record.id === props.selectedExecutionId ? 'execution-row execution-row--active' : 'execution-row'
}

const executionCellRenderers = {
  status: statusCell<TaskExecution>((record) => metaOf(EXECUTION_STATUS_META, record.status)),
  startTime: displayCell<TaskExecution>((record) => record.startTime, 'datetime'),
  durationMs: textCell<TaskExecution>((record) => formatDuration(record.durationMs)),
}

const stepCellRenderers = {
  stepOrder: textCell<ExecutionStepResult>((record) => `#${record.stepOrder}`, 'mono'),
  actionType: textCell<ExecutionStepResult>(
      (record) => metaOf(ACTION_TYPE_META, record.actionType as ActionType | null | undefined).label,
  ),
  assertType: textCell<ExecutionStepResult>((record) => assertTypeLabel(record.assertType)),
  assertResult: statusCell<ExecutionStepResult>((record) => stepResultMeta(record.assertResult)),
  durationMs: textCell<ExecutionStepResult>((record) => formatDuration(record.durationMs)),
  locatorStrategy: tagCell<ExecutionStepResult>(
      (record) => record.locatorStrategy ?? LOCATOR_STRATEGY.PRIMARY,
      (record) => metaOf(LOCATOR_STRATEGY_META, record.locatorStrategy ?? LOCATOR_STRATEGY.PRIMARY).color,
  ),
}
</script>

<template>
  <a-modal v-model:open="visible" :footer="null" :title="title" :width="1080" destroy-on-close>
    <div class="section-title">执行记录</div>
    <a-spin :spinning="executionsLoading">
      <DataTable
          v-if="executions.length > 0"
          :cell-renderers="executionCellRenderers"
          :columns="EXECUTION_COLUMNS"
          :custom-row="customRow"
          :data-source="executions"
          :row-class-name="rowClassName"
          size="small"
      >
        <template #bodyCell="{column, record}">
          <template v-if="column.key === 'case'">
            <span class="mono text-muted">{{ formatText(record.caseNo) }}</span>
            <span class="case-name">{{ formatText(record.caseName) }}</span>
          </template>
          <template v-else-if="column.key === 'action'">
            <a-tooltip :title="canDebug(record.status) ? '' : '仅已结束的执行记录可发起单步调试'">
              <ActionButton
                  :disabled="!canDebug(record.status)"
                  :show-icon="false"
                  action="default"
                  size="small"
                  text="单步调试"
                  type="link"
                  @click.stop="emitDebug(record)"
              />
            </a-tooltip>
          </template>
        </template>
      </DataTable>
      <a-empty v-else-if="!executionsLoading" description="暂无执行记录，等待节点执行（TD-125）"/>
    </a-spin>

    <div v-if="selectedExecution?.screenshotUrl || selectedExecution?.videoUrl" class="media-block">
      <div class="section-title">执行截图与录像</div>
      <div class="media-row">
        <a-image v-if="selectedExecution?.screenshotUrl" :src="selectedExecution.screenshotUrl" :width="240"/>
        <a
            v-if="selectedExecution?.videoUrl"
            :href="selectedExecution.videoUrl"
            rel="noopener noreferrer"
            target="_blank"
        >
          查看录像
        </a>
      </div>
    </div>

    <div class="section-title">步骤结果</div>
    <div class="step-summary">
      <div class="step-summary__item">
        <div class="text-muted">总步骤数</div>
        <div class="step-summary__value">{{ summary.totalSteps }}</div>
      </div>
      <div class="step-summary__item">
        <div class="text-muted">通过</div>
        <div class="step-summary__value step-summary__value--pass">
          <CheckCircleOutlined/>
          {{ summary.passedSteps }}
        </div>
      </div>
      <div class="step-summary__item">
        <div class="text-muted">失败</div>
        <div class="step-summary__value step-summary__value--fail">{{ summary.failedSteps }}</div>
      </div>
      <div class="step-summary__item">
        <div class="text-muted">总耗时</div>
        <div class="step-summary__value">{{ summary.durationText }}</div>
      </div>
    </div>

    <a-spin :spinning="stepsLoading">
      <DataTable
          v-if="steps.length > 0"
          :cell-renderers="stepCellRenderers"
          :columns="STEP_RESULT_COLUMNS"
          :data-source="steps"
          :scroll="{y: 320}"
          size="small"
      />
      <a-empty v-else-if="!stepsLoading" description="暂无步骤结果"/>
    </a-spin>

    <ModalFooter>
      <ActionButton action="default" text="关闭" @click="visible = false"/>
      <ActionButton :show-icon="false" action="default" text="导出失败用例报告" @click="emit('export-report')"/>
      <ActionButton
          :show-icon="false"
          action="default"
          text="重跑失败用例（含失败步骤）"
          type="primary"
          @click="emit('rerun-failed')"
      />
    </ModalFooter>
  </a-modal>
</template>

<style scoped>
.section-title {
  margin: 8px 0 10px;
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}

.case-name {
  margin-inline-start: 8px;
}

.media-block {
  margin-top: 12px;
}

.media-row {
  display: flex;
  align-items: center;
  gap: 16px;
}

.execution-row {
  cursor: pointer;
}

:deep(.execution-row--active) > td {
  background: #eff6ff;
}

.step-summary {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.step-summary__item {
  padding: 10px 12px;
  border: 1px solid #eef0f4;
  border-radius: 8px;
  text-align: center;
}

.step-summary__value {
  margin-top: 4px;
  font-size: 20px;
  font-weight: 700;
  color: #0f172a;
}

.step-summary__value--pass {
  color: #16a34a;
}

.step-summary__value--fail {
  color: #dc2626;
}
</style>
