<!--
  失败用例列表
  渲染失败用例明细，上报标记原因、关联缺陷操作

  @Author ByDWL
-->
<script lang="ts" setup>
defineProps<{
  // 失败用例
  cases: FailedCaseDetail[]
}>()

const emit = defineEmits<{
  mark: [item: FailedCaseDetail]
  'create-defect': [caseNo: string]
  'analyze-root-cause': [item: FailedCaseDetail]
}>()
</script>

<template>
  <SectionCard class="section-card">
    <template #title>
      <span>失败用例详情</span>
      <a-tag class="title-tag" color="error">{{ cases.length }} 条失败</a-tag>
    </template>

    <div class="failed-list">
      <div v-for="item in cases" :key="item.executionId" class="failed-item">
        <div class="failed-head">
          <div>
            <span class="mono text-muted">{{ item.caseNo }}</span>
            <span class="failed-name">{{ item.caseName }}</span>
          </div>
          <div class="failed-head__right">
            <StatusTag v-if="item.manualReason" :meta="metaOf(FAILURE_REASON_META, item.manualReason)"/>
            <a-tag v-else>待标记</a-tag>
          </div>
        </div>

        <div class="failed-step"><span class="text-muted">失败步骤：</span>{{ item.failedStep }}</div>
        <div class="mono failed-error">{{ item.errorMessage }}</div>

        <div v-if="item.aiRootCause" class="ai-block">
          <div class="ai-block__head">
            <span class="ai-title">AI 根因分析</span>
            <a-tag v-if="item.aiConfidence !== undefined" color="purple"
            >置信度 {{ item.aiConfidence }}%
            </a-tag>
          </div>
          <p class="ai-text">{{ item.aiRootCause }}</p>
          <p v-if="item.manualRemark" class="text-muted ai-text">人工备注：{{ item.manualRemark }}</p>
        </div>

        <div class="failed-actions">
                    <span class="text-muted">
                        {{ item.manualReason ? '已标记' : '尚未标记失败原因' }}
                    </span>
          <div>
            <ActionButton
                :text="item.aiRootCause ? '重新分析' : 'AI 根因分析'"
                action="default"
                size="small"
                @click="emit('analyze-root-cause', item)"
            >
              <template #icon>
                <ExperimentOutlined/>
              </template>
            </ActionButton>
            <ActionButton
                action="default"
                size="small"
                text="关联缺陷"
                @click="emit('create-defect', item.caseNo)"
            >
              <template #icon>
                <BugOutlined/>
              </template>
            </ActionButton>
            <ActionButton
                action="edit"
                ghost
                size="small"
                text="标记原因"
                type="primary"
                @click="emit('mark', item)"
            />
          </div>
        </div>
      </div>

      <a-empty v-if="cases.length === 0" description="当前报告暂无失败用例"/>
    </div>
  </SectionCard>
</template>

<style scoped>
.title-tag {
  margin-inline-start: 8px;
}

.failed-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.failed-item {
  padding: 12px 14px;
  border: 1px solid #eef0f4;
  border-radius: 8px;
}

.failed-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.failed-name {
  margin-inline-start: 8px;
  font-weight: 600;
  color: #0f172a;
}

.failed-step {
  margin-top: 8px;
  font-size: 13px;
}

.failed-error {
  margin-top: 4px;
  font-size: 12px;
  color: #dc2626;
  /* 错误堆栈含换行与超长选择器，保留换行并强制断词避免横向溢出 */
  white-space: pre-wrap;
  word-break: break-word;
}

.ai-block {
  margin-top: 10px;
  padding: 10px 12px;
  background: #f8fafc;
  border-radius: 8px;
}

.ai-block__head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.ai-title {
  font-size: 12px;
  font-weight: 600;
  color: #475569;
}

.ai-text {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.6;
  /* AI 根因与人工备注可能含长英文串与换行，保留换行并强制断词 */
  white-space: pre-wrap;
  word-break: break-word;
}

.failed-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 10px;
  font-size: 12px;
}

.failed-actions > div {
  display: flex;
  gap: 8px;
}
</style>
