<!--
  用例步骤面板
  职责：展示步骤表格、元素名称和断言文案，编辑步骤与版本事件交由父级处理

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 当前用例 ID，用于打开版本历史
  caseId: Id
  // 步骤列表
  steps: CaseStep[]
  // 页面元素库，用于解析元素名称
  elements: PageElement[]
}>()

const emit = defineEmits<{
  edit: [steps: CaseStep[]]
  versions: [caseId: Id]
}>()

const elementMap = computed(() => new Map(props.elements.map((element) => [String(element.id), element])))

function elementLabel(step: CaseStep): string {
  if (!step.elementId) {
    return '-'
  }
  const element = elementMap.value.get(String(step.elementId))
  return element ? `${element.elementCode} ${element.elementName}` : `#${step.elementId}`
}

function assertText(step: CaseStep): string {
  if (!step.assertType) {
    return '-'
  }
  const label = ASSERT_TYPE_META[step.assertType]?.label ?? step.assertType
  return step.assertValue ? `${label}：${step.assertValue}` : label
}

const cellRenderers = {
  element: textCell<CaseStep>((record) => elementLabel(record), 'mono'),
  action: textCell<CaseStep>((record) => metaOf(ACTION_TYPE_META, record.actionType).label),
  assert: textCell<CaseStep>((record) => assertText(record)),
}
</script>

<template>
  <CaseDetailSection title="步骤">
    <template #actions>
      <div class="case-steps__actions">
        <ActionButton
            :show-icon="false"
            action="edit"
            size="small"
            text="编辑步骤"
            @click="emit('edit', steps)"
        />
        <ActionButton
            :show-icon="false"
            action="default"
            size="small"
            text="版本历史"
            type="link"
            @click="emit('versions', caseId)"
        />
      </div>
    </template>

    <DataTable :cell-renderers="cellRenderers" :columns="CASE_STEP_COLUMNS" :data-source="steps" size="small"/>
    <div v-if="!steps.length" class="case-steps__empty text-muted">暂未编排步骤，执行节点不会产生实际操作</div>
  </CaseDetailSection>
</template>

<style scoped>
.case-steps__actions {
  display: flex;
  gap: 8px;
}

.case-steps__empty {
  margin-top: 8px;
  font-size: 12px;
}
</style>
