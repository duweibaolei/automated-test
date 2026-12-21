<!--
  变更分析详情面板
  职责：渲染分析主体、影响范围、关联提交与 AI 摘要，支持圈选调整和人工范围新增

  @Author ByDWL
-->
<script lang="ts" setup>
import {COLOR_PRIMARY} from '@/constants/theme'
import type {ManualScopeFormState, ScopeSelectionFormState} from '../config'
import {
  ANALYSIS_DETAIL_DESCRIPTION_FIELDS,
  formatChangeSize,
  MANUAL_SCOPE_FORM_FIELDS,
  SCOPE_SELECTION_FORM_FIELDS,
} from '../config'
import {AI_SUMMARY_SOURCE, AI_SUMMARY_STATUS, IMPACT_KIND, SELECTION_SOURCE} from '@/constants/status'

const props = defineProps<{
  // 详情数据
  detail: ChangeAnalysisDetail | null
  // 详情加载中
  loading: boolean
  // 详情加载失败
  error: boolean
}>()

// AI / 人工 / 生效三值
const riskTriple = computed(() => riskLevelTriple(props.detail?.analysis ?? {}))

const emit = defineEmits<{
  retry: []
  refresh: []
  'adjust-risk': []
  'create-regression-task': []
}>()

const analysisId = computed(() => props.detail?.analysis.id)

const commitCellRenderers = {
  commitHash: textCell<GitCommit>((record) => formatNullableText(record.commitHash), 'mono', {
    fontWeight: 600,
    color: COLOR_PRIMARY,
  }),
  changeSize: textCell<GitCommit>((record) => formatChangeSize(record)),
  commitTime: textCell<GitCommit>((record) => formatDateTimeOrUnknown(record.commitTime)),
}

// 圈选调整弹窗状态
const selectionOpen = ref(false)
const selectionSubmitting = ref(false)
const selectionForm = reactive<ScopeSelectionFormState>({reason: ''})
const selectionTarget = ref<{ scopeId: string; selected: boolean; scopeName: string } | null>(null)

// 人工新增范围弹窗状态
const manualOpen = ref(false)
const manualSubmitting = ref(false)
const manualForm = reactive({
  scopeType: 'backend_api' as ScopeType,
  scopeName: '',
  scopePath: '',
  reason: '',
})

const scopeTypeOptions: SelectOption<ScopeType>[] = (Object.keys(SCOPE_TYPE_META) as ScopeType[]).map((value) => ({
  value,
  label: SCOPE_TYPE_META[value].label,
}))

const manualScopeFields = computed<FieldSchema<ManualScopeFormState>[]>(() =>
    MANUAL_SCOPE_FORM_FIELDS.map((field) =>
        field.name === 'scopeType' ? {...field, options: scopeTypeOptions, props: {allowClear: false}} : field,
    ),
)

function openSelection(scope: AffectedScope, selected: boolean) {
  selectionTarget.value = {
    scopeId: String(scope.id),
    selected,
    scopeName: scope.scopeName,
  }
  selectionForm.reason = ''
  selectionOpen.value = true
}

async function submitSelection() {
  if (!analysisId.value || !selectionTarget.value) {
    return
  }
  selectionSubmitting.value = true
  try {
    await updateScopeSelection(String(analysisId.value), {
      items: [{scopeId: selectionTarget.value.scopeId, selected: selectionTarget.value.selected}],
      reason: selectionForm.reason || undefined,
    })
    selectionOpen.value = false
    message.success('圈选结果已更新')
    emit('refresh')
  } finally {
    selectionSubmitting.value = false
  }
}

function openManual() {
  manualForm.scopeType = 'backend_api'
  manualForm.scopeName = ''
  manualForm.scopePath = ''
  manualForm.reason = ''
  manualOpen.value = true
}

async function submitManual() {
  if (!analysisId.value) {
    return
  }
  if (!manualForm.scopeName.trim() || !manualForm.scopePath.trim()) {
    message.warning('请填写范围名称与路径')
    return
  }
  manualSubmitting.value = true
  try {
    await addManualScope(String(analysisId.value), {
      scopeType: manualForm.scopeType,
      scopeName: manualForm.scopeName.trim(),
      scopePath: manualForm.scopePath.trim(),
      reason: manualForm.reason || undefined,
    })
    manualOpen.value = false
    message.success('人工范围已新增')
    emit('refresh')
  } finally {
    manualSubmitting.value = false
  }
}

async function removeScope(scope: AffectedScope) {
  if (!analysisId.value) {
    return
  }
  await removeManualScope(String(analysisId.value), String(scope.id))
  message.success('人工范围已删除')
  emit('refresh')
}

async function resetScope(scope: AffectedScope) {
  if (!analysisId.value) {
    return
  }
  await resetScopeSelection(String(analysisId.value), String(scope.id))
  message.success('已恢复自动结论')
  emit('refresh')
}

function scopeIcon(type: ScopeType) {
  const map = {
    frontend_page: GlobalOutlined,
    frontend_component: ToolOutlined,
    backend_api: CloudSyncOutlined,
    backend_service: BranchesOutlined,
    database_table: DatabaseOutlined,
  }
  return map[type]
}

function aiSummaryStatusText(status?: string, error?: string) {
  if (status === AI_SUMMARY_STATUS.PENDING || status === AI_SUMMARY_STATUS.GENERATING || !status) {
    return 'AI 摘要生成中，稍后刷新详情查看'
  }
  if (status === AI_SUMMARY_STATUS.UNAVAILABLE) {
    return `AI 摘要暂不可用${error ? `：${error}` : ''}`
  }
  return ''
}

function aiSummarySectionLabel(base: string, status?: string) {
  return status === AI_SUMMARY_STATUS.GENERATED ? base : `${base}（引擎启发式）`
}
</script>

<template>
  <SectionCard class="panel-card">
    <a-spin :spinning="loading">
      <a-empty v-if="error" description="变更分析详情加载失败">
        <ActionButton
            :show-icon="false"
            action="refresh"
            text="重新加载"
            type="primary"
            @click="emit('retry')"
        />
      </a-empty>

      <a-empty v-else-if="!detail" description="请选择左侧分析记录查看详情"/>

      <template v-else>
        <div class="section-title">
          <span>变更详情 — {{ detail.analysis.analysisNo }}</span>
          <div class="detail-tags">
            <StatusTag :meta="metaOf(RISK_LEVEL_META, riskTriple.effective)"/>
            <StatusTag :meta="metaOf(ANALYSIS_STATUS_META, detail.analysis.status)"/>
            <a-tooltip
                :title="
                                detail.analysis.status === ANALYSIS_STATUS.COMPLETED ? '' : '分析完成后才能生成回归任务'
                            "
            >
              <ActionButton
                  :disabled="detail.analysis.status !== ANALYSIS_STATUS.COMPLETED"
                  :show-icon="false"
                  action="default"
                  size="small"
                  text="生成回归任务"
                  @click="emit('create-regression-task')"
              />
            </a-tooltip>
            <ActionButton
                :show-icon="false"
                action="default"
                size="small"
                text="调整风险等级"
                @click="emit('adjust-risk')"
            />
          </div>
        </div>

        <DescriptionList
            :column="1"
            :data="detail.analysis"
            :fields="ANALYSIS_DETAIL_DESCRIPTION_FIELDS"
            bordered
            size="small"
        >
          <template #startCommitHash>
            <span class="mono">{{ formatCommitRange(detail.analysis) }}</span>
          </template>
          <template #triggerSource>
            <StatusTag :meta="metaOf(TRIGGER_SOURCE_META, detail.analysis.triggerSource)"/>
          </template>
          <template #riskLevel>
                        <span class="risk-triple">
                            <StatusTag v-if="riskTriple.ai" :meta="metaOf(RISK_LEVEL_META, riskTriple.ai)"/>
                            <span v-else class="text-muted">AI -</span>
                            <StatusTag v-if="riskTriple.manual" :meta="metaOf(RISK_LEVEL_META, riskTriple.manual)"/>
                            <span v-else class="text-muted">人工 -</span>
                            <StatusTag
                                v-if="riskTriple.effective"
                                :meta="metaOf(RISK_LEVEL_META, riskTriple.effective)"
                            />
                            <span v-else class="text-muted">生效 -</span>
                        </span>
          </template>
        </DescriptionList>

        <SectionCard class="ai-card" size="small">
          <div class="ai-card__title">AI 分析摘要</div>
          <p
              v-if="aiSummaryStatusText(detail.analysis.aiSummaryStatus, detail.analysis.aiSummaryError)"
              class="ai-card__status"
          >
            {{ aiSummaryStatusText(detail.analysis.aiSummaryStatus, detail.analysis.aiSummaryError) }}
          </p>
          <p>
            <strong>{{ aiSummarySectionLabel('变更概述', detail.analysis.aiSummaryStatus) }}：</strong
            >{{ formatNullableText(detail.analysis.aiSummary) }}
          </p>
          <p>
            <strong>{{ aiSummarySectionLabel('测试建议', detail.analysis.aiSummaryStatus) }}：</strong
            >{{ formatNullableText(detail.analysis.aiTestSuggestion) }}
          </p>
          <p v-if="detail.analysis.aiSummarySource">
            <strong>摘要来源：</strong
            >{{
              detail.analysis.aiSummarySource === AI_SUMMARY_SOURCE.HEURISTIC
                  ? '服务内启发式'
                  : '真实模型'
            }}
          </p>
        </SectionCard>

        <div class="sub-title scope-header">
          <span>影响范围</span>
          <ActionButton
              :show-icon="false"
              action="create"
              size="small"
              text="新增人工范围"
              type="link"
              @click="openManual"
          />
        </div>
        <a-empty v-if="detail.scopes.length === 0" description="暂无影响范围数据"/>
        <div v-else class="scope-list">
          <div v-for="scope in detail.scopes" :key="scope.id" class="scope-item">
            <component :is="scopeIcon(scope.scopeType)" class="scope-icon"/>
            <div class="scope-body">
              <div class="scope-name">{{ scope.scopeName }}</div>
              <div class="scope-path mono">{{ scope.scopePath }}</div>
              <div class="scope-reason">{{ scope.selectionReason || scopeSelectionReason(scope) }}</div>
              <div v-if="scope.evidence" class="scope-evidence mono">依据：{{ scope.evidence }}</div>
            </div>
            <div class="scope-tags">
              <StatusTag :meta="metaOf(SCOPE_TYPE_META, scope.scopeType)"/>
              <StatusTag :meta="metaOf(IMPACT_KIND_META, scope.impactKind)"/>
              <a-tag v-if="scope.selectionSource === SELECTION_SOURCE.MANUAL" color="orange">人工</a-tag>
              <a-tag :color="isScopeIncluded(scope) ? 'success' : 'default'">
                {{ scopeSelectionLabel(scope) }}
              </a-tag>
              <a-checkbox
                  :checked="isScopeIncluded(scope)"
                  @change="openSelection(scope, ($event.target as HTMLInputElement).checked)"
              >
                选入
              </a-checkbox>
              <ActionButton
                  v-if="scope.impactKind === IMPACT_KIND.MANUAL_ADDED"
                  :show-icon="false"
                  action="default"
                  danger
                  size="small"
                  text="删除"
                  type="link"
                  @click="removeScope(scope)"
              />
              <ActionButton
                  v-else-if="scope.selectionSource === SELECTION_SOURCE.MANUAL"
                  :show-icon="false"
                  action="default"
                  size="small"
                  text="恢复自动"
                  type="link"
                  @click="resetScope(scope)"
              />
            </div>
          </div>
        </div>

        <div class="sub-title">关联提交</div>
        <a-empty v-if="detail.commits.length === 0" description="暂无关联提交数据"/>
        <DataTable
            v-else
            :cell-renderers="commitCellRenderers"
            :columns="DETAIL_COMMIT_COLUMNS"
            :data-source="detail.commits"
            size="small"
        />

        <div class="sub-title">手动补充说明</div>
        <p class="manual-description">{{ formatNullableText(detail.analysis.manualDescription) }}</p>

        <a-modal
            v-model:open="selectionOpen"
            :confirm-loading="selectionSubmitting"
            title="调整圈选结果"
            @ok="submitSelection"
        >
          <p class="dialog-target">
            {{ selectionTarget?.scopeName }}：{{ selectionTarget?.selected ? '选入回归' : '取消选入' }}
          </p>
          <SchemaForm :fields="SCOPE_SELECTION_FORM_FIELDS" :model="selectionForm"/>
        </a-modal>

        <a-modal
            v-model:open="manualOpen"
            :confirm-loading="manualSubmitting"
            title="新增人工影响范围"
            @ok="submitManual"
        >
          <SchemaForm :fields="manualScopeFields" :model="manualForm"/>
        </a-modal>
      </template>
    </a-spin>
  </SectionCard>
</template>

<style scoped>
.panel-card {
  min-height: 420px;
  border-radius: 10px;
}

.section-title {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.detail-tags {
  display: flex;
  gap: 6px;
}

.risk-triple {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.sub-title {
  margin: 20px 0 10px;
  font-size: 14px;
  font-weight: 600;
}

.scope-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.scope-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 12px;
  background: #f8fafc;
  border-radius: 8px;
}

.scope-icon {
  margin-top: 2px;
  color: #2563eb;
}

.scope-body {
  flex: 1;
  min-width: 0;
}

.scope-name {
  font-size: 13px;
  font-weight: 500;
}

.scope-path {
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}

.scope-reason {
  margin-top: 4px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.65);
}

.scope-evidence {
  margin-top: 2px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
  word-break: break-all;
}

.scope-tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
  max-width: 260px;
}

.ai-card {
  margin-top: 16px;
  background: #f0f7ff;
  border: 1px solid #dbeafe;
  border-radius: 8px;
}

.ai-card__title {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: #1d4ed8;
}

.ai-card p {
  margin: 0 0 6px;
  font-size: 12px;
  line-height: 1.7;
  color: rgba(0, 0, 0, 0.65);
}

.ai-card .ai-card__status {
  color: #b45309;
}

.manual-description {
  margin: 0;
  font-size: 13px;
  color: rgba(0, 0, 0, 0.65);
}
</style>
