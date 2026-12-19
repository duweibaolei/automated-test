<!--
  列表页工具栏
  职责：统一左右操作区的布局、换行与间距

  @Author ByDWL
-->

<script lang="ts" setup></script>

<template>
  <div class="page-toolbar">
    <div class="page-toolbar__left">
      <slot name="left"/>
    </div>
    <div class="page-toolbar__right">
      <slot name="right"/>
    </div>
  </div>
</template>

<style scoped>
.page-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.page-toolbar__left,
.page-toolbar__right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
</style>
