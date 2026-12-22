<!--
  单步调试会话步骤信息
  职责：展示调试会话状态、当前步骤进度、最后事件时间与过期时间

  @Author ByDWL
-->
<script lang="ts" setup>
import StatusTag from '@/components/StatusTag.vue'
import DisplayValue from '@/components/DisplayValue.vue'
import type {StatusMeta} from '@/utils/status'
import type {DebugSessionDetail} from '../../debug-types'

defineProps<{
  // 调试会话详情
  detail: DebugSessionDetail | null
  // 会话状态展示元数据
  statusMeta: StatusMeta
}>()
</script>

<template>
  <div class="debug-row">
    <span class="debug-label">状态</span>
    <StatusTag :meta="statusMeta"/>
  </div>
  <div class="debug-row">
    <span class="debug-label">当前步骤</span>
    <span class="debug-value"> {{ detail?.currentStepOrder ?? 0 }} / {{ detail?.totalSteps ?? 0 }} </span>
  </div>
  <div class="debug-row">
    <span class="debug-label">最后事件</span>
    <span class="debug-value">
            <DisplayValue :value="detail?.lastEventAt" type="datetime"/>
        </span>
  </div>
  <div class="debug-row">
    <span class="debug-label">过期时间</span>
    <span class="debug-value">
            <DisplayValue :value="detail?.expiresAt" type="datetime"/>
        </span>
  </div>
</template>

<style scoped>
.debug-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.debug-label {
  width: 76px;
  color: rgba(0, 0, 0, 0.55);
}

.debug-value {
  font-weight: 600;
}
</style>
