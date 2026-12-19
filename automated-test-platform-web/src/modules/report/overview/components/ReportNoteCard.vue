<!--
  报告备注卡片
  渲染测试备注与编辑入口

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 备注内容
  note?: string
  // 编辑人
  editor: string
  // 更新时间
  createdAt: string
}>()

const emit = defineEmits<{
  edit: []
}>()
</script>

<template>
  <SectionCard class="section-card" title="测试备注">
    <p class="note-text">{{ note }}</p>
    <div class="note-meta">
      <span class="text-muted">{{ editor }} · {{ formatRelative(createdAt) }} 编辑</span>
      <ActionButton action="edit" size="small" text="编辑备注" type="link" @click="emit('edit')"/>
    </div>
  </SectionCard>
</template>

<style scoped>
.note-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: #334155;
}

.note-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 8px;
}
</style>
