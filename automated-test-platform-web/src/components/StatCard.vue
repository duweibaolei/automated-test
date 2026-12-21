<!--
  统计卡片

  @Author ByDWL
-->

<script lang="ts" setup>
import {COLOR_PRIMARY} from '@/constants/theme'

defineProps<StatCardItem>()
</script>

<template>
  <a-card :bordered="false" class="stat-card">
    <div class="stat-card__head">
      <span class="stat-label">{{ label }}</span>
      <span v-if="$slots.icon" :style="{color: accent || COLOR_PRIMARY}" class="stat-card__icon">
                <slot name="icon"/>
            </span>
    </div>
    <div class="stat-value">{{ value }}</div>
    <div v-if="extra" class="stat-extra">{{ extra }}</div>
  </a-card>
</template>

<style scoped>
.stat-card {
  height: 100%;
  border-radius: 10px;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.06);
}

.stat-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.stat-card__icon {
  font-size: 18px;
}
</style>
