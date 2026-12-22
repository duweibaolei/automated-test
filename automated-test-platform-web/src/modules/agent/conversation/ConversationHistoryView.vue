<!--
  Agent 会话历史

  左侧会话按 sessionId 聚合分页，右侧展示选中会话的消息；工具调用按钮受按钮权限控制
  @Author ByDWL
-->

<script lang="ts" setup>
import DisplayValue from '@/components/DisplayValue.vue'
import {
  CONVERSATION_FILTER_FIELDS,
  roleColor,
  roleLabel,
  SESSION_COLUMNS,
  TOOL_CALL_COLUMNS,
  toolCallColor
} from './config'

const authStore = useAuthStore()

const {
  sessions,
  loading,
  keyword,
  selectedSessionId,
  messages,
  messagesLoading,
  toolCallVisible,
  toolCallRunId,
  toolCalls,
  toolCallsLoading,
  pagination,
  search,
  handleTableChange,
  selectSession,
  openToolCalls,
} = useConversationHistory()

// reactive 会自动解包 keyword ref，筛选组件的更新可直接同步原查询状态
const filterModel: ConversationFilterState = reactive({keyword})

const sessionCellRenderers = {
  sessionId: (record: ConversationSession) =>
      h('a', {style: {fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace'}}, record.sessionId),
  lastActiveAt: displayCell<ConversationSession>((record) => record.lastActiveAt, 'datetime'),
}

const toolCallCellRenderers = {
  latencyMs: (record: ToolCallRecord) =>
      h(
          DisplayValue,
          {value: record.latencyMs},
          {default: ({text, empty}: { text: string; empty: boolean }) => (empty ? text : `${text}ms`)},
      ),
  status: tagCell<ToolCallRecord>(
      (record) => record.status,
      (record) => toolCallColor(record.status),
  ),
  errorMessage: displayCell<ToolCallRecord>((record) => record.errorMessage),
}

// 行点击选中会话
function rowEvents(record: ConversationSession) {
  return {onClick: () => void selectSession(record)}
}
</script>

<template>
  <div class="page">
    <PageHeader description="按会话聚合查看 Agent 编排记录；一个会话下可包含多次运行" title="Agent 会话历史"/>

    <a-row :gutter="16">
      <a-col :lg="10" :xs="24">
        <SectionCard class="panel" title="会话列表">
          <template #extra>
            <FilterBar
                :fields="CONVERSATION_FILTER_FIELDS"
                :model="filterModel"
                :show-reset="false"
                :show-search="false"
                compact
                @search="search"
            />
          </template>
          <DataTable
              :cell-renderers="sessionCellRenderers"
              :columns="SESSION_COLUMNS"
              :custom-row="rowEvents"
              :data-source="sessions"
              :loading="loading"
              :pagination="pagination"
              :scroll="{x: 520}"
              row-key="sessionId"
              @change="handleTableChange"
          />
        </SectionCard>
      </a-col>

      <a-col :lg="14" :xs="24">
        <SectionCard :title="selectedSessionId ? `会话详情 · ${selectedSessionId}` : '会话详情'" class="panel">
          <a-spin :spinning="messagesLoading">
            <a-timeline v-if="messages.length > 0">
              <a-timeline-item
                  v-for="message in messages"
                  :key="message.id"
                  :color="roleColor(message.role)"
              >
                <div class="message-head">
                  <a-tag :color="roleColor(message.role)">{{ roleLabel(message.role) }}</a-tag>
                  <DisplayValue :value="message.createdAt" class="muted" type="datetime"/>
                  <ActionButton
                      v-if="message.runId && authStore.hasPermission(PERM_CONVERSATION_DETAIL)"
                      :show-icon="false"
                      action="default"
                      size="small"
                      text="工具调用"
                      type="link"
                      @click="openToolCalls(message.runId)"
                  />
                </div>
                <p class="message-content">{{ message.content }}</p>
                <p v-if="message.runId" class="muted">runId: {{ message.runId }}</p>
              </a-timeline-item>
            </a-timeline>
            <a-empty v-else description="选择左侧会话查看消息"/>
          </a-spin>
        </SectionCard>
      </a-col>
    </a-row>

    <a-modal
        v-model:open="toolCallVisible"
        :footer="null"
        :title="`工具调用留痕${toolCallRunId ? ` · ${toolCallRunId}` : ''}`"
        width="860px"
    >
      <DataTable
          :cell-renderers="toolCallCellRenderers"
          :columns="TOOL_CALL_COLUMNS"
          :data-source="toolCalls"
          :loading="toolCallsLoading"
          :scroll="{x: 760}"
          size="small"
      />
    </a-modal>
  </div>
</template>

<style scoped>
.page {
  padding: 20px;
}

.panel {
  min-height: 560px;
  border-radius: 12px;
}

.message-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.message-content {
  margin: 6px 0 2px;
  color: #0f172a;
  white-space: pre-wrap;
  word-break: break-word;
}

.muted {
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}
</style>
