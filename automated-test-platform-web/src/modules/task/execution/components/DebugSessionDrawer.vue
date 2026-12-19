<!--
  单步调试抽屉
  流程：打开时创建调试会话并每 2 秒轮询详情，展示状态、步骤、截图与错误，
  提供下一步/继续/停止操作；关闭抽屉只清理定时器，不停止会话

  @Author ByDWL
-->
<script lang="ts" setup>
import {DEBUG_SESSION_STATUS} from '@/constants/status'
import {
  continueDebugSession,
  createDebugSession,
  getDebugSession,
  nextDebugSession,
  stopDebugSession,
} from '../debug-api'
import type {DebugSessionDetail} from '../debug-types'

// 轮询间隔统一维护在 constants/common，此处保留语义化别名
const POLL_INTERVAL_MS = DEFAULT_POLL_INTERVAL_MS

// 终态集合
const TERMINAL_STATUSES = [
  DEBUG_SESSION_STATUS.COMPLETED,
  DEBUG_SESSION_STATUS.STOPPED,
  DEBUG_SESSION_STATUS.FAILED,
  DEBUG_SESSION_STATUS.EXPIRED,
] as const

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

const sessionId = ref<Id>()
const detail = ref<DebugSessionDetail | null>(null)
const loading = ref(false)
const actionLoading = ref(false)
const errorMessage = ref('')
let timer: ReturnType<typeof setInterval> | null = null

const title = computed(() => `单步调试 — ${props.executionLabel || props.executionId || ''}`)
const statusMeta = computed(() => debugStatusMeta(detail.value?.status))
const actions = computed(() => debugActions(detail.value?.status))
const isTerminal = computed(() =>
    TERMINAL_STATUSES.includes(detail.value?.status as (typeof TERMINAL_STATUSES)[number]),
)
const screenshotSrc = computed(() => {
  const shot = detail.value?.currentScreenshot
  return shot ? `data:image/png;base64,${shot}` : ''
})
const errorText = computed(() => {
  const current = detail.value
  if (!current) {
    return errorMessage.value
  }
  if (current.errorMessage) {
    return current.errorMessage
  }
  if (current.status === DEBUG_SESSION_STATUS.FAILED) {
    return '调试执行失败，请查看节点日志'
  }
  if (current.status === DEBUG_SESSION_STATUS.EXPIRED) {
    return '调试会话已超时或失联，请重新发起'
  }
  return errorMessage.value
})

// 停止轮询并清理定时器
function stopPolling(): void {
  if (timer !== null) {
    clearInterval(timer)
    timer = null
  }
}

// 启动轮询
function startPolling(): void {
  stopPolling()
  timer = setInterval(() => {
    void refresh()
  }, POLL_INTERVAL_MS)
}

// 刷新一次详情
async function refresh(): Promise<void> {
  if (!sessionId.value) {
    return
  }
  try {
    detail.value = await getDebugSession(sessionId.value)
    if (isTerminal.value) {
      stopPolling()
    }
  } catch {
    errorMessage.value = '调试会话详情加载失败'
    stopPolling()
  }
}

// 打开抽屉时创建会话并开始轮询
async function openSession(): Promise<void> {
  stopPolling()
  sessionId.value = undefined
  detail.value = null
  errorMessage.value = ''
  if (!props.executionId) {
    errorMessage.value = '缺少执行记录，无法发起调试'
    return
  }
  loading.value = true
  try {
    sessionId.value = await createDebugSession(props.executionId)
    await refresh()
    if (!isTerminal.value) {
      startPolling()
    }
  } catch {
    errorMessage.value = '调试会话创建失败'
  } finally {
    loading.value = false
  }
}

// 执行控制操作并立即刷新
async function runAction(action: (id: Id) => Promise<void>): Promise<void> {
  if (!sessionId.value || actionLoading.value) {
    return
  }
  actionLoading.value = true
  try {
    await action(sessionId.value)
    await refresh()
  } catch {
    // 统一请求层已提示错误
  } finally {
    actionLoading.value = false
  }
}

watch(
    () => props.open,
    (open) => {
      if (open) {
        void openSession()
      } else {
        stopPolling()
      }
    },
)

onUnmounted(stopPolling)
</script>

<template>
  <a-drawer v-model:open="visible" :title="title" :width="520">
    <a-spin :spinning="loading">
      <div class="debug-panel">
        <div class="debug-row">
          <span class="debug-label">状态</span>
          <StatusTag :meta="statusMeta"/>
        </div>
        <div class="debug-row">
          <span class="debug-label">当前步骤</span>
          <span class="debug-value">
                        {{ detail?.currentStepOrder ?? 0 }} / {{ detail?.totalSteps ?? 0 }}
                    </span>
        </div>
        <div class="debug-row">
          <span class="debug-label">最后事件</span>
          <span class="debug-value">
                        <DisplayValue :value="detail?.lastEventAt" type="datetime"/>
                    </span>
        </div>
        <div class="debug-row">
          <span class="debug-label">过期时间</span>
          <span class="debug-value">
                        <DisplayValue :value="detail?.expiresAt" type="datetime"/>
                    </span>
        </div>

        <a-alert v-if="errorText" :message="errorText" show-icon type="error"/>

        <div class="debug-section-title">当前步骤截图</div>
        <div class="debug-screenshot">
          <img v-if="screenshotSrc" :src="screenshotSrc" alt="当前步骤截图"/>
          <a-empty v-else description="暂无截图"/>
        </div>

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

.debug-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.debug-label {
  width: 76px;
  color: rgba(0, 0, 0, 0.55);
}

.debug-value {
  font-weight: 600;
}

.debug-section-title {
  margin-top: 8px;
  font-size: 13px;
  font-weight: 600;
}

.debug-screenshot {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 180px;
  padding: 8px;
  border: 1px dashed #d9d9d9;
  border-radius: 8px;
  background: #fafafa;
}

.debug-screenshot img {
  max-width: 100%;
  max-height: 320px;
  object-fit: contain;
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
