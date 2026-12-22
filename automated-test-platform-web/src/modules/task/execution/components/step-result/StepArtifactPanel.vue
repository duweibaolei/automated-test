<!--
  执行步骤结果截图与录像产物面板
  职责：从执行记录列表中定位当前选中记录，展示其截图与录像入口

  @Author ByDWL
-->
<script lang="ts" setup>
import type {Id} from '@/types/common'
import type {TaskExecution} from '../../../shared/types'

const props = defineProps<{
  // 执行记录列表
  executions: TaskExecution[]
  // 当前选中的执行记录 ID
  selectedExecutionId?: Id
}>()

// 当前选中的执行记录，用于展示截图与录像
const selectedExecution = computed<TaskExecution | null>(
    () => props.executions.find((item) => item.id === props.selectedExecutionId) ?? null,
)
</script>

<template>
  <div v-if="selectedExecution?.screenshotUrl || selectedExecution?.videoUrl" class="media-block">
    <div class="section-title">执行截图与录像</div>
    <div class="media-row">
      <a-image v-if="selectedExecution?.screenshotUrl" :src="selectedExecution.screenshotUrl" :width="240"/>
      <a
          v-if="selectedExecution?.videoUrl"
          :href="selectedExecution.videoUrl"
          rel="noopener noreferrer"
          target="_blank"
      >
        查看录像
      </a>
    </div>
  </div>
</template>

<style scoped>
.section-title {
  margin: 8px 0 10px;
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}

.media-block {
  margin-top: 12px;
}

.media-row {
  display: flex;
  align-items: center;
  gap: 16px;
}
</style>
