<!--
  单步调试抽屉
  流程：打开时创建调试会话并每 2 秒轮询详情，展示状态、步骤、截图与错误，
  提供下一步/继续/停止操作；关闭抽屉只清理定时器，不停止会话

  @Author ByDWL
-->
<script lang="ts" setup>
import {continueDebugSession, nextDebugSession, stopDebugSession} from '../debug-api'
import DebugSessionInfo from './debug-session/DebugSessionInfo.vue'
import DebugScreenshotPanel from './debug-session/DebugScreenshotPanel.vue'
import {useDebugSession} from './debug-session/useDebugSession'

const props = defineProps<{
  // 是否显示
  open: boolean
  // 来源执行记录 ID
  executionId?: Id
  // 执行记录标题（用例编号 + 名称）
  executionLabel?: string
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
}>()

const visible = computed<boolean>({
  get: () => props.open,
  set: (value) => emit('update:open', value),
})

const {detail, loading, actionLoading, title, statusMeta, actions, screenshotSrc, errorText, runAction} =
    useDebugSession({
      open: toRef(props, 'open'),
      executionId: toRef(props, 'executionId'),
      executionLabel: toRef(props, 'executionLabel'),
    })
</script>

<template>
  <a-drawer v-model:open="visible" :title="title" :width="520">
    <a-spin :spinning="loading">
      <div class="debug-panel">
        <DebugSessionInfo :detail="detail" :status-meta="statusMeta"/>

        <a-alert v-if="errorText" :message="errorText" show-icon type="error"/>

        <DebugScreenshotPanel :src="screenshotSrc"/>

        <div class="debug-actions">
          <ActionButton
              :disabled="!actions.next"
              :loading="actionLoading"
              :show-icon="false"
              action="default"
              text="下一步"
              type="primary"
              @click="runAction(nextDebugSession)"
          />
          <ActionButton
              :disabled="!actions.continue"
              :loading="actionLoading"
              :show-icon="false"
              action="default"
              text="继续"
              @click="runAction(continueDebugSession)"
          />
          <ActionButton
              :disabled="!actions.stop"
              :loading="actionLoading"
              :show-icon="false"
              action="default"
              danger
              text="停止"
              @click="runAction(stopDebugSession)"
          />
        </div>
        <p class="debug-hint text-muted">关闭抽屉不会停止调试会话；会话终态后自动停止轮询。</p>
      </div>
    </a-spin>
  </a-drawer>
</template>

<style scoped>
.debug-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.debug-actions {
  display: flex;
  gap: 8px;
}

.debug-hint {
  margin: 0;
  font-size: 12px;
}
</style>
