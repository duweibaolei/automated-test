<!--
  用例详情摘要
  职责：展示编号、名称、状态与只读描述，编辑和删除事件交由父级处理

  @Author ByDWL
-->
<script lang="ts" setup>
import {healthColor, healthStatus} from '../config'

defineProps<{
  // 当前用例详情
  testCase: TestCaseDetail
}>()

const emit = defineEmits<{
  edit: [record: TestCaseDetail]
  remove: [record: TestCaseDetail]
}>()
</script>

<template>
  <div>
    <div class="case-summary__head">
      <div>
        <div class="case-summary__title">
          <span class="mono text-muted">{{ testCase.caseNo }}</span>
          <strong>{{ testCase.caseName }}</strong>
        </div>
        <div class="case-summary__meta">
          <StatusTag :meta="metaOf(CASE_STATUS_META, testCase.status)"/>
          <StatusTag :meta="metaOf(CASE_SOURCE_META, testCase.source)"/>
          <StatusTag :meta="metaOf(CASE_PRIORITY_META, testCase.priority)"/>
          <span class="text-muted">版本 v{{ testCase.version }}</span>
        </div>
      </div>
      <div class="case-summary__actions">
        <ActionButton
            :show-icon="false"
            action="edit"
            size="small"
            text="编辑"
            @click="emit('edit', testCase)"
        />
        <ActionButton
            :show-icon="false"
            action="default"
            danger
            size="small"
            text="删除"
            type="default"
            @click="emit('remove', testCase)"
        />
      </div>
    </div>

    <DescriptionList
        :bordered="false"
        :data="testCase"
        :fields="CASE_DETAIL_DESCRIPTION_FIELDS"
        class="case-summary__description"
    >
      <template #healthScore="{value}">
        <a-progress
            :percent="Number(value)"
            :status="healthStatus(Number(value))"
            :stroke-color="healthColor(Number(value))"
            size="small"
        />
      </template>
    </DescriptionList>
  </div>
</template>

<style scoped>
.case-summary__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f3f9;
}

.case-summary__title {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 8px;
  font-size: 15px;
}

.case-summary__meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
  font-size: 12px;
}

.case-summary__actions {
  display: flex;
  gap: 8px;
}

.case-summary__description {
  margin-top: 16px;
}
</style>
