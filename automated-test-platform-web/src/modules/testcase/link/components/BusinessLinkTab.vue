<!--
  业务链路列表页签

  @Author ByDWL
-->
<script lang="ts" setup>
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'
import type {LinkRebuildFormState} from '../config'
import {LINK_REBUILD_FORM_FIELDS} from '../config'

defineProps<{
  // 链路列表
  links: BusinessLink[]
  // 加载状态
  loading?: boolean
  // 重建中
  rebuilding?: boolean
}>()

const emit = defineEmits<{
  create: []
  edit: [record: BusinessLink]
  delete: [record: BusinessLink]
  rebuild: [payload: { linkId: BusinessLink['id']; analysisId: Id }]
}>()

// 重建弹窗开关
const rebuildOpen = ref(false)
// 重建目标链路
const rebuildTarget = ref<BusinessLink | null>(null)
// 变更分析 ID
const rebuildForm = reactive<LinkRebuildFormState>({analysisId: undefined})

// 打开重建弹窗
function openRebuild(link: BusinessLink): void {
  rebuildTarget.value = link
  rebuildForm.analysisId = undefined
  rebuildOpen.value = true
}

// 提交重建
function confirmRebuild(): void {
  if (!rebuildTarget.value || !rebuildForm.analysisId) {
    message.warning('请输入变更分析 ID')
    return
  }
  emit('rebuild', {linkId: rebuildTarget.value.id, analysisId: rebuildForm.analysisId})
  rebuildOpen.value = false
}
</script>

<template>
  <div>
    <PageToolbar>
      <template #left>
        <span class="text-muted">已识别 {{ links.length }} 条业务链路</span>
      </template>
      <template #right>
        <ActionButton action="create" text="新增链路" @click="emit('create')"/>
      </template>
    </PageToolbar>

    <a-spin :spinning="loading">
      <a-empty v-if="!links.length && !loading" description="暂无业务链路"/>
      <div v-else class="card-list">
        <SectionCard v-for="link in links" :key="link.id" class="entity-card">
          <div class="link-head">
            <div class="link-title">
              <span class="mono text-muted">{{ link.linkNo }}</span>
              <span class="link-name">{{ link.linkName }}</span>
            </div>
            <div class="link-tags">
              <StatusTag :meta="metaOf(CASE_SOURCE_META, link.source)"/>
              <a-badge
                  :status="link.status === NUMERIC_FLAG_TRUE ? 'success' : 'default'"
                  :text="link.status === NUMERIC_FLAG_TRUE ? '启用' : '已停用'"
              />
            </div>
          </div>

          <p class="text-muted link-desc">
            <DisplayValue :value="link.description"/>
          </p>

          <div class="flow">
            <template v-for="(node, index) in link.nodes ?? []" :key="node.id">
              <a-tooltip :title="node.nodeIdentifier">
                                <span :class="`flow-node--${node.nodeType}`" class="flow-node">
                                    {{ node.nodeName }}
                                </span>
              </a-tooltip>
              <span v-if="index < (link.nodes?.length ?? 0) - 1" class="flow-arrow">→</span>
            </template>
            <span v-if="!(link.nodes?.length ?? 0)" class="text-muted">暂无节点</span>
          </div>

          <div class="link-meta">
            <span><ApartmentOutlined/> 关联 {{ link.caseCount ?? 0 }} 条用例</span>
            <span>
                            <DisplayValue :value="link.updatedBy"/> · 更新于
                            <DisplayValue :value="link.updatedAt" type="datetime"/>
                        </span>
          </div>

          <div class="link-actions">
            <ActionButton
                :disabled="rebuilding"
                :show-icon="false"
                action="default"
                size="small"
                text="重建依赖图"
                type="link"
                @click="openRebuild(link)"
            />
            <ActionButton
                :show-icon="false"
                action="edit"
                size="small"
                type="link"
                @click="emit('edit', link)"
            />
            <DeleteAction
                cancel-text="取消"
                ok-text="删除"
                title="确认删除该业务链路？"
                @confirm="emit('delete', link)"
            />
          </div>
        </SectionCard>
      </div>
    </a-spin>

    <a-modal
        v-model:open="rebuildOpen"
        :confirm-loading="rebuilding"
        cancel-text="取消"
        ok-text="重建"
        title="重建依赖图"
        @ok="confirmRebuild"
    >
      <p class="text-muted">
        将按所选变更分析的影响范围同步「{{ rebuildTarget?.linkName }}」的节点，本次未出现的旧节点会被移除。
      </p>
      <SchemaForm :fields="LINK_REBUILD_FORM_FIELDS" :model="rebuildForm"/>
    </a-modal>
  </div>
</template>

<style scoped>
.link-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.link-title {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.link-name {
  font-size: 15px;
  font-weight: 600;
}

.link-tags {
  display: flex;
  align-items: center;
  gap: 8px;
}

.link-desc {
  margin: 10px 0;
  font-size: 12px;
}

.flow {
  margin-bottom: 12px;
}

.flow-node {
  border: 1px solid transparent;
}

.flow-node--frontend_page {
  background: #eff6ff;
  color: #1d4ed8;
}

.flow-node--frontend_component {
  background: #ecfeff;
  color: #0e7490;
}

.flow-node--backend_api {
  background: #eef2ff;
  color: #4338ca;
}

.flow-node--backend_service {
  background: #f5f3ff;
  color: #6d28d9;
}

.flow-node--database_table {
  background: #fffbeb;
  color: #b45309;
}

.link-meta {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 8px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}

.link-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}
</style>
