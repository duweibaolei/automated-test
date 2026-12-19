<!--
  统计卡片栅格
  职责：按统一栅格渲染统计卡片集合

  @Author ByDWL
-->

<script lang="ts" setup>
defineProps<{
  cards: StatCardItem[]
}>()
</script>

<template>
  <div class="stat-grid">
    <StatCard
        v-for="(card, index) in cards"
        :key="`${card.label}-${index}`"
        :accent="card.accent"
        :extra="card.extra"
        :label="card.label"
        :value="card.value"
    />
  </div>
</template>
