<!--
  测试任务中心
  流程：任务列表管理、执行节点管理、定时任务配置，状态与处理逻辑下沉到 useTaskCenter

  @Author ByDWL
-->
<script lang="ts" setup>
// 页内 Tab
type TaskTab = 'tasks' | 'nodes' | 'scheduled'

const activeTab = ref<TaskTab>('tasks')

const {
  tasks,
  taskFilter,
  taskPage,
  taskPageSize,
  taskTotal,
  taskLoading,
  taskError,
  taskOverview,
  logFilter,
  logTask,
  logExecution,
  logSteps,
  logEntries,
  logLoading,
  nodes,
  nodeFilter,
  nodeLoading,
  nodeOverview,
  scalingConfig,
  caseOptions,
  envOptions,
  createModalOpen,
  editModalOpen,
  editingForm,
  importModalOpen,
  stepModalOpen,
  nodeModalOpen,
  editingNode,
  openCreateNode,
  debugDrawerOpen,
  debugExecution,
  stepTask,
  executions,
  selectedExecutionId,
  steps,
  executionsLoading,
  stepsLoading,
  stepSummary,
  submitCreateForm,
  onCasesImported,
  submitNodeForm,
  pauseTask,
  resumeTask,
  stopTask,
  runTask,
  rerunTask,
  rerunFailed,
  viewReport,
  openEditTask,
  submitEditForm,
  removeTask,
  openStepModal,
  openDebugDrawer,
  selectExecution,
  checkNode,
  checkAllNodes,
  enableNode,
  disableNode,
  saveScalingConfig,
  editNode,
  removeNode,
  exportStepReport,
  rerunFailedSteps,
  testNodeConnection,
} = useTaskCenter()
</script>

<template>
  <div class="page">
    <PageHeader description="管理测试任务的执行与执行节点" title="测试任务中心">
      <template #extra>
        <ActionButton action="import" text="导入外部用例" @click="importModalOpen = true">
          <template #icon>
            <DownloadOutlined/>
          </template>
        </ActionButton>
        <ActionButton action="create" text="手动创建任务" @click="createModalOpen = true"/>
      </template>
    </PageHeader>

    <a-tabs v-model:active-key="activeTab">
      <a-tab-pane key="tasks" tab="任务列表">
        <div class="task-layout">
          <TaskListTab
              v-model:filter="taskFilter"
              v-model:page="taskPage"
              :error-message="taskError"
              :loading="taskLoading"
              :overview="taskOverview"
              :page-size="taskPageSize"
              :tasks="tasks"
              :total="taskTotal"
              @pause-task="pauseTask"
              @resume-task="resumeTask"
              @stop-task="stopTask"
              @run-task="runTask"
              @edit-task="openEditTask"
              @remove-task="removeTask"
              @view-report="viewReport"
              @rerun-task="rerunTask"
              @rerun-failed="rerunFailed"
              @open-steps="openStepModal"
          />
          <TaskLogPanel
              v-model:filter="logFilter"
              :execution="logExecution"
              :loading="logLoading"
              :logs="logEntries"
              :steps="logSteps"
              :task="logTask"
          />
        </div>
      </a-tab-pane>

      <a-tab-pane key="nodes" tab="执行节点">
        <ExecNodeTab
            v-model:filter="nodeFilter"
            :loading="nodeLoading"
            :nodes="nodes"
            :overview="nodeOverview"
            :scaling-config="scalingConfig"
            @create="openCreateNode"
            @check-all="checkAllNodes"
            @check-node="checkNode"
            @enable-node="enableNode"
            @disable-node="disableNode"
            @save-scaling-config="saveScalingConfig"
            @edit-node="editNode"
            @remove-node="removeNode"
        />
      </a-tab-pane>

      <a-tab-pane key="scheduled" tab="定时任务">
        <ScheduledTaskTab :case-options="caseOptions" :env-options="envOptions"/>
      </a-tab-pane>
    </a-tabs>

    <CreateTaskModal
        v-model:open="createModalOpen"
        :browser-options="BROWSER_OPTIONS"
        :case-options="caseOptions"
        :concurrency-options="CONCURRENCY_OPTIONS"
        :cron-presets="CRON_PRESETS"
        :env-options="envOptions"
        :retry-options="RETRY_OPTIONS"
        @submit="submitCreateForm"
    />

    <CreateTaskModal
        v-model:open="editModalOpen"
        :browser-options="BROWSER_OPTIONS"
        :case-options="caseOptions"
        :concurrency-options="CONCURRENCY_OPTIONS"
        :cron-presets="CRON_PRESETS"
        :env-options="envOptions"
        :initial-form="editingForm"
        :retry-options="RETRY_OPTIONS"
        mode="edit"
        @submit="submitEditForm"
    />

    <ImportCaseModal v-model:open="importModalOpen" @imported="onCasesImported"/>

    <StepResultModal
        v-model:open="stepModalOpen"
        :executions="executions"
        :executions-loading="executionsLoading"
        :selected-execution-id="selectedExecutionId"
        :steps="steps"
        :steps-loading="stepsLoading"
        :summary="stepSummary"
        :task="stepTask"
        @select-execution="selectExecution"
        @debug-execution="openDebugDrawer"
        @export-report="exportStepReport"
        @rerun-failed="rerunFailedSteps"
    />

    <DebugSessionDrawer
        v-model:open="debugDrawerOpen"
        :execution-id="debugExecution?.id"
        :execution-label="[debugExecution?.caseNo, debugExecution?.caseName].filter(Boolean).join(' ')"
    />

    <ExecNodeModal
        v-model:open="nodeModalOpen"
        :browser-options="BROWSER_OPTIONS"
        :node="editingNode"
        @submit="submitNodeForm"
        @test-connection="testNodeConnection"
    />
  </div>
</template>

<style scoped>
.task-layout {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(300px, 1fr);
  gap: 16px;
  align-items: start;
}

@media (max-width: 1200px) {
  .task-layout {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
