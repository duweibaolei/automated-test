<!--
  弹窗底部操作区
  职责：统一按钮组的右对齐、间距与窄屏换行

  @Author ByDWL
-->

<script lang="ts" setup></script>

<template>
  <div class="modal-footer">
    <slot/>
  </div>
</template>

<style scoped>
.modal-footer {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 16px;
}
</style>
