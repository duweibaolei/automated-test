<!--
  缺陷记录卡片
  渲染缺陷记录列表，上报录入、流转、关闭、重开、编辑、删除操作

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 缺陷列表
  defects: DefectRecord[]
}>()

const emit = defineEmits<{
  create: []
  flow: [item: DefectRecord]
  close: [item: DefectRecord]
  reopen: [item: DefectRecord]
  edit: [item: DefectRecord]
  remove: [item: DefectRecord]
}>()
</script>

<template>
  <SectionCard class="section-card">
    <template #title>
      <span>缺陷记录</span>
      <ActionButton action="create" size="small" text="录入" type="link" @click="emit('create')"/>
    </template>

    <div class="defect-list">
      <div v-for="item in defects" :key="item.id" class="defect-item">
        <div class="defect-head">
          <span class="mono text-muted">{{ item.defectNo }}</span>
          <span class="defect-title">{{ item.defectTitle }}</span>
        </div>
        <div class="defect-tags">
          <StatusTag :meta="metaOf(DEFECT_SEVERITY_META, item.severity)"/>
          <StatusTag :meta="metaOf(DEFECT_STATUS_META, item.status)"/>
          <a-tag v-if="item.caseNo" color="blue">🔗 {{ item.caseNo }}</a-tag>
        </div>
        <div class="defect-meta">
          <span>👤 提单人: {{ formatText(item.createdBy) }}</span>
          <span>🕐 {{ formatRelative(item.createdAt) }}</span>
          <span v-if="item.resolvedBy">🛠️ {{ item.resolvedBy }}</span>
          <span v-if="item.resolvedAt">🕒 <DisplayValue :value="item.resolvedAt" type="datetime"/></span>
        </div>
        <div class="defect-actions">
          <ActionButton
              v-if="item.status === DEFECT_STATUS.OPEN || item.status === DEFECT_STATUS.REOPENED"
              action="default"
              size="small"
              text="标记为已解决"
              type="link"
              @click="emit('flow', item)"
          >
            <template #icon>
              <CheckCircleOutlined/>
            </template>
          </ActionButton>
          <ActionButton
              v-else-if="item.status === DEFECT_STATUS.RESOLVED"
              :show-icon="false"
              action="default"
              size="small"
              text="验证并关闭"
              type="link"
              @click="emit('close', item)"
          />
          <ActionButton
              v-else
              action="default"
              size="small"
              text="重新打开"
              type="link"
              @click="emit('reopen', item)"
          >
            <template #icon>
              <RedoOutlined/>
            </template>
          </ActionButton>
          <ActionButton action="edit" size="small" type="link" @click="emit('edit', item)"/>
          <ActionButton
              action="default"
              danger
              size="small"
              text="删除"
              type="link"
              @click="emit('remove', item)"
          >
            <template #icon>
              <DeleteOutlined/>
            </template>
          </ActionButton>
        </div>
      </div>

      <a-empty v-if="defects.length === 0" description="暂无缺陷记录"/>
    </div>
  </SectionCard>
</template>

<style scoped>
.defect-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.defect-item {
  padding: 12px 14px;
  border: 1px solid #eef0f4;
  border-radius: 8px;
}

.defect-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.defect-title {
  margin-inline-start: 8px;
  font-weight: 600;
  color: #0f172a;
}

.defect-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
}

.defect-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  margin-top: 6px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.55);
}

.defect-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 6px;
}
</style>
