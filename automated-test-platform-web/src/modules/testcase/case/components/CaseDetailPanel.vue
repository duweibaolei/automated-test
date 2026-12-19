<!--
  用例详情面板
  职责：编排摘要、步骤、覆盖范围与绑定子组件，保留原有对外事件协议

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 当前选中的用例，空表示未选中
  testCase: TestCaseDetail | null
  // 全部可用标签
  tags: CaseTag[]
  // 全部可用业务链路
  links: BusinessLink[]
  // 全部可用测试数据集
  dataSets: TestDataSet[]
  // 页面元素库，用于展示步骤绑定的元素名
  elements: PageElement[]
}>()

const emit = defineEmits<{
  edit: [record: TestCaseDetail]
  remove: [record: TestCaseDetail]
  'edit-steps': [steps: CaseStep[]]
  'open-versions': [caseId: Id]
  'bind-tags': [tagIds: Id[]]
  'unbind-tag': [tagId: Id]
  'clear-tags': []
  'bind-links': [linkIds: Id[]]
  'unbind-link': [linkId: Id]
  'clear-links': []
  'bind-data-sets': [dataSetIds: Id[]]
  'unbind-data-set': [dataSetId: Id]
  'clear-data-sets': []
}>()

// 追加绑定候选仍来自完整资源列表，已绑定项由通用绑定区过滤
const tagOptions = computed<SelectOption<Id>[]>(() => props.tags.map((tag) => ({label: tag.tagName, value: tag.id})))
const linkOptions = computed<SelectOption<Id>[]>(() =>
    props.links.map((link) => ({label: `${link.linkNo} ${link.linkName}`, value: link.id})),
)
const dataSetOptions = computed<SelectOption<Id>[]>(() =>
    props.dataSets.map((dataSet) => ({label: dataSet.setName, value: dataSet.id})),
)

const boundTags = computed<CaseBindingItem[]>(() =>
    (props.testCase?.tags ?? []).map((tag) => ({id: tag.id, label: tag.tagName})),
)
const boundLinks = computed<CaseBindingItem[]>(() =>
    (props.testCase?.links ?? []).map((link) => ({
      id: link.id,
      label: `${link.linkNo} ${link.linkName}`,
      color: 'cyan',
    })),
)
const boundDataSets = computed<CaseBindingItem[]>(() =>
    (props.testCase?.dataSets ?? []).map((dataSet) => ({
      id: dataSet.id,
      label: dataSet.setName,
      color: 'purple',
    })),
)

// 标签颜色来自标签配置，未知颜色沿用原蓝色兜底
function tagColor(item: CaseBindingItem): string {
  const tag = props.testCase?.tags?.find((bound) => bound.id === item.id)
  return TAG_COLOR_MAP[tag?.tagColor ?? ''] || 'blue'
}
</script>

<template>
  <SectionCard class="panel-card detail-card">
    <a-empty v-if="!testCase" description="请选择左侧用例查看详情"/>
    <template v-else>
      <CaseDetailSummary :test-case="testCase" @edit="emit('edit', $event)" @remove="emit('remove', $event)"/>

      <CaseStepsPanel
          :case-id="testCase.id"
          :elements="elements"
          :steps="testCase.steps || []"
          @edit="emit('edit-steps', $event)"
          @versions="emit('open-versions', $event)"
      />

      <CaseScopePanel :scopes="testCase.scopeRelations"/>

      <CaseBindingSection
          :bound-items="boundTags"
          :case-id="testCase.id"
          :options="tagOptions"
          :tag-color="tagColor"
          clear-title="确认清空该用例的全部标签？"
          empty-text="暂未绑定标签"
          placeholder="选择标签后追加绑定"
          title="标签"
          @bind="emit('bind-tags', $event)"
          @clear="emit('clear-tags')"
          @unbind="emit('unbind-tag', $event)"
      />

      <CaseBindingSection
          :bound-items="boundLinks"
          :case-id="testCase.id"
          :options="linkOptions"
          clear-title="确认清空该用例的全部链路？"
          empty-text="暂未绑定业务链路"
          placeholder="选择链路后追加绑定"
          title="业务链路"
          @bind="emit('bind-links', $event)"
          @clear="emit('clear-links')"
          @unbind="emit('unbind-link', $event)"
      />

      <CaseBindingSection
          :bound-items="boundDataSets"
          :case-id="testCase.id"
          :options="dataSetOptions"
          clear-title="确认清空该用例的全部数据集？"
          empty-text="暂未绑定测试数据集"
          placeholder="选择数据集后追加绑定（执行时取最早绑定的一份）"
          title="测试数据集"
          @bind="emit('bind-data-sets', $event)"
          @clear="emit('clear-data-sets')"
          @unbind="emit('unbind-data-set', $event)"
      />
    </template>
  </SectionCard>
</template>

<style scoped>
.panel-card {
  border-radius: 10px;
}

.detail-card {
  min-height: 640px;
}
</style>
