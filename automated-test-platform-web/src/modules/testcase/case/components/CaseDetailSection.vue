<!--
  用例详情分区
  职责：统一分区标题、右侧操作区与内容间距，不承载业务事件

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 分区标题
  title: string
}>()
</script>

<template>
  <section class="case-detail-section">
    <div v-if="$slots.actions" class="section-head">
      <span class="section-title">{{ title }}</span>
      <div class="detail-actions">
        <slot name="actions"/>
      </div>
    </div>
    <span v-else class="section-title">{{ title }}</span>
    <slot/>
  </section>
</template>

<style scoped>
.case-detail-section {
  margin-top: 20px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.detail-actions {
  display: flex;
  gap: 8px;
}
</style>
