<!--
  影响范围区块
  职责：渲染影响范围列表、入选状态与行内维护操作，组合圈选调整和人工新增弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
import {
  BranchesOutlined,
  CloudSyncOutlined,
  DatabaseOutlined,
  GlobalOutlined,
  ToolOutlined,
} from '@ant-design/icons-vue'
import {IMPACT_KIND, SELECTION_SOURCE} from '@/constants/status'
import {IMPACT_KIND_META, metaOf, SCOPE_TYPE_META} from '@/utils/status'
import type {Id, ScopeType} from '@/types/common'
import type {AffectedScope} from '@/modules/analysis/shared/types'
import {isScopeIncluded, scopeSelectionLabel, scopeSelectionReason} from '../../config'
import ManualScopeModal from './ManualScopeModal.vue'
import ScopeSelectionModal from './ScopeSelectionModal.vue'
import {useAnalysisScope} from './useAnalysisScope'

const props = defineProps<{
  // 当前分析 ID
  analysisId?: Id
  // 影响范围列表
  scopes: AffectedScope[]
}>()

const emit = defineEmits<{
  // 范围圈选或人工范围变更后通知详情面板刷新
  refresh: []
}>()

const {
  selectionOpen,
  selectionSubmitting,
  selectionForm,
  selectionTarget,
  manualOpen,
  manualSubmitting,
  manualForm,
  manualScopeFields,
  openSelection,
  submitSelection,
  openManual,
  submitManual,
  removeScope,
  resetScope,
} = useAnalysisScope(
    () => props.analysisId,
    () => emit('refresh'),
)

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
</script>

<template>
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
  <a-empty v-if="scopes.length === 0" description="暂无影响范围数据"/>
  <div v-else class="scope-list">
    <div v-for="scope in scopes" :key="scope.id" class="scope-item">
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

  <ScopeSelectionModal
      v-model:open="selectionOpen"
      :form="selectionForm"
      :submitting="selectionSubmitting"
      :target="selectionTarget"
      @submit="submitSelection"
  />

  <ManualScopeModal
      v-model:open="manualOpen"
      :fields="manualScopeFields"
      :form="manualForm"
      :submitting="manualSubmitting"
      @submit="submitManual"
  />
</template>

<style scoped>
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
</style>
