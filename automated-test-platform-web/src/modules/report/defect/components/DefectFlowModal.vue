<!--
  缺陷流转弹窗
  确认将缺陷流转为已解决，解决人与解决时间由后端按当前登录用户与系统时间记录

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 流转对象
  target: DefectRecord | null
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: []
}>()

const title = computed(() => `标记缺陷为已解决（${props.target?.defectNo ?? ''}）`)
</script>

<template>
  <FormModal
      :open="open"
      :title="title"
      :width="560"
      confirm-text="确认流转为已解决"
      destroy-on-close
      @submit="emit('submit')"
      @update:open="emit('update:open', $event)"
  >
    <div class="defect-flow-summary">
      <span class="mono">{{ target?.defectNo }}</span>
      <span>{{ target?.defectTitle }}</span>
      <StatusTag v-if="target" :meta="metaOf(DEFECT_SEVERITY_META, target.severity)"/>
      <span class="flow-arrow">→ 流转为已解决</span>
    </div>
    <a-alert
        class="flow-alert"
        description="解决人取当前登录用户，解决时间由系统记录。当前流程：待解决 → 已解决 →（测试验证通过后）已关闭。"
        message="流转后下一步"
        show-icon
        type="info"
    />
  </FormModal>
</template>

<style scoped>
.defect-flow-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
  font-size: 13px;
}

.flow-arrow {
  color: #2563eb;
}

.flow-alert {
  margin-bottom: 8px;
}
</style>
