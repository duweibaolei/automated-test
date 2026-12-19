<!--
  任务卡片
  职责：展示单个任务的进度、状态与可用操作按钮

  @Author ByDWL
-->
<script lang="ts" setup>
import {progressStatus} from '../config'

defineProps<{
  // 任务数据
  task: TaskListItem
}>()

defineEmits<{
  pause: []
  resume: []
  stop: []
  run: []
  edit: []
  remove: []
  'view-report': []
  rerun: []
  'rerun-failed': []
  'open-steps': []
}>()
</script>

<template>
  <a-card :bordered="false" class="task-card">
    <div class="task-head">
      <div class="task-title">
        <span class="mono text-muted">{{ task.taskNo }}</span>
        <span class="task-name">{{ task.taskName }}</span>
        <StatusTag :meta="metaOf(TRIGGER_SOURCE_META, task.triggerSource)"/>
        <StatusTag :meta="metaOf(TASK_STATUS_META, task.status)"/>
      </div>
    </div>

    <div class="task-meta">
      <span>🧪 {{ task.totalCount }} 用例</span>
      <span>🖥️ {{ task.browserLabel }}</span>
      <span
      >⏱️ {{ task.status === TASK_STATUS.RUNNING ? '已执行' : '' }}
                {{ formatDuration(task.durationMs) }}</span
      >
      <span>👤 {{ formatText(task.triggerUserName) }}</span>
    </div>

    <a-progress :percent="task.progress" :status="progressStatus(task)" :stroke-width="8" size="small"/>

    <div class="task-result">
            <span class="text-muted">
                {{ task.progress }}% · {{ task.passedCount }} 通过
                <template v-if="task.failedCount"> · {{ task.failedCount }} 失败</template>
            </span>
      <div class="task-actions">
        <template v-if="task.status === TASK_STATUS.RUNNING">
          <ActionButton action="default" size="small" text="暂停" @click="$emit('pause')">
            <template #icon>
              <PauseCircleOutlined/>
            </template>
          </ActionButton>
          <ActionButton action="default" danger size="small" text="终止" @click="$emit('stop')">
            <template #icon>
              <StopOutlined/>
            </template>
          </ActionButton>
          <ActionButton action="default" size="small" text="查看报告" @click="$emit('view-report')">
            <template #icon>
              <FileTextOutlined/>
            </template>
          </ActionButton>
        </template>
        <template v-else-if="task.status === TASK_STATUS.PAUSED">
          <ActionButton action="execute" size="small" text="恢复" type="primary" @click="$emit('resume')"/>
          <ActionButton action="default" danger size="small" text="终止" @click="$emit('stop')">
            <template #icon>
              <StopOutlined/>
            </template>
          </ActionButton>
          <ActionButton action="default" size="small" text="查看报告" @click="$emit('view-report')">
            <template #icon>
              <FileTextOutlined/>
            </template>
          </ActionButton>
        </template>
        <template v-else-if="task.status === TASK_STATUS.PENDING">
          <ActionButton action="execute" size="small" text="立即执行" type="primary" @click="$emit('run')"/>
          <ActionButton action="edit" size="small" @click="$emit('edit')"/>
          <a-popconfirm
              cancel-text="取消"
              ok-text="删除"
              title="删除后不可恢复，确认删除该任务？"
              @confirm="$emit('remove')"
          >
            <ActionButton action="default" danger size="small" text="删除">
              <template #icon>
                <DeleteOutlined/>
              </template>
            </ActionButton>
          </a-popconfirm>
        </template>
        <template v-else>
          <ActionButton action="view" size="small" text="步骤结果" @click="$emit('open-steps')">
            <template #icon>
              <ProfileOutlined/>
            </template>
          </ActionButton>
          <ActionButton action="default" size="small" text="查看报告" @click="$emit('view-report')">
            <template #icon>
              <FileTextOutlined/>
            </template>
          </ActionButton>
          <ActionButton
              :text="task.status === TASK_STATUS.FAILED ? '重新执行失败用例' : '重新执行'"
              action="refresh"
              size="small"
              @click="task.status === TASK_STATUS.FAILED ? $emit('rerun-failed') : $emit('rerun')"
          />
        </template>
      </div>
    </div>
  </a-card>
</template>

<style scoped>
.task-card {
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.06);
}

.task-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.task-title {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.task-name {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
}

.task-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin: 8px 0 4px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.55);
}

.task-result {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 8px;
  font-size: 12px;
}

.task-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
