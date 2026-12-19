<!--
  测试用例与业务链路管理视图

  @Author ByDWL
-->
<script lang="ts" setup>
import type {TestCaseTabKey} from './types'

const activeTab = ref<TestCaseTabKey>('cases')

const {
  keyword,
  automationStatus,
  casePage,
  casePageSize,
  cases,
  caseTotal,
  caseLoading,
  selectedCaseId,
  selectedCase,
  stepModalOpen,
  stepEditorSteps,
  stepSaving,
  versionDrawerOpen,
  caseVersions,
  versionLoading,
  openStepEditor,
  saveSteps,
  rollbackVersion,
  openVersions,
  caseModalOpen,
  caseModalMode,
  editingCase,
  linkModalOpen,
  elementModalOpen,
  tagModalOpen,
  datasetModalOpen,
  batchBindModalOpen,
  editingLink,
  editingElement,
  editingTag,
  editingDataset,
  businessLinks,
  pageElements,
  caseTags,
  testDataSets,
  linkLoading,
  rebuildingLinks,
  rebuildLink,
  elementLoading,
  tagLoading,
  datasetLoading,
  selectCase,
  openCreateCase,
  editCase,
  removeCase,
  submitCase,
  bindTagsToSelected,
  unbindTagFromSelected,
  clearSelectedTags,
  bindLinksToSelected,
  unbindLinkFromSelected,
  clearSelectedLinks,
  bindDataSetsToSelected,
  unbindDataSetFromSelected,
  clearSelectedDataSets,
  ensureTabLoaded,
  openCreateLink,
  editLink,
  submitLink,
  removeLink,
  openCreateElement,
  editElement,
  submitElement,
  removeElement,
  openCreateTag,
  editTag,
  submitTag,
  openBatchBind,
  submitBatchBind,
  removeTag,
  openCreateDataset,
  editDataset,
  submitDataset,
  removeDataSet,
  loadCases,
} = useTestCaseView()

// AI 用例生成弹窗
const aiGenerateOpen = ref(false)

// 外部用例导入弹窗
const importOpen = ref(false)

// 步骤编辑器可选元素
const elementOptions = computed(() =>
    pageElements.value.map((element) => ({
      value: element.id,
      label: `${element.elementCode} ${element.elementName}`,
    })),
)

// 切换页签时按需加载数据
function handleTabChange(key: string | number): void {
  void ensureTabLoaded(key as TestCaseTabKey)
}
</script>

<template>
  <div class="page">
    <PageHeader description="用例列表、覆盖范围、业务链路、元素库、标签与数据集管理" title="测试用例与业务链路管理">
      <template #extra>
        <ActionButton action="import" text="导入用例" @click="importOpen = true"/>
        <ActionButton :show-icon="false" action="default" text="AI 生成用例" @click="aiGenerateOpen = true"/>
        <ActionButton action="create" text="新增用例" @click="openCreateCase"/>
      </template>
    </PageHeader>

    <a-tabs v-model:active-key="activeTab" class="testcase-tabs" @change="handleTabChange">
      <a-tab-pane key="cases" tab="测试用例">
        <a-row :gutter="16">
          <a-col :xl="15" :xs="24">
            <CaseListPanel
                v-model:automation-status="automationStatus"
                v-model:keyword="keyword"
                v-model:page="casePage"
                :cases="cases"
                :loading="caseLoading"
                :page-size="casePageSize"
                :selected-id="selectedCaseId"
                :total="caseTotal"
                @select="selectCase"
                @edit-case="editCase"
                @remove-case="removeCase"
            />
          </a-col>
          <a-col :xl="9" :xs="24">
            <CaseDetailPanel
                :data-sets="testDataSets"
                :elements="pageElements"
                :links="businessLinks"
                :tags="caseTags"
                :test-case="selectedCase"
                @edit="editCase"
                @remove="removeCase"
                @edit-steps="openStepEditor"
                @open-versions="openVersions"
                @bind-tags="bindTagsToSelected"
                @unbind-tag="unbindTagFromSelected"
                @clear-tags="clearSelectedTags"
                @bind-links="bindLinksToSelected"
                @unbind-link="unbindLinkFromSelected"
                @clear-links="clearSelectedLinks"
                @bind-data-sets="bindDataSetsToSelected"
                @unbind-data-set="unbindDataSetFromSelected"
                @clear-data-sets="clearSelectedDataSets"
            />
          </a-col>
        </a-row>
      </a-tab-pane>
      <a-tab-pane key="links" tab="业务链路">
        <BusinessLinkTab
            :links="businessLinks"
            :loading="linkLoading"
            :rebuilding="rebuildingLinks"
            @create="openCreateLink"
            @delete="removeLink"
            @edit="editLink"
            @rebuild="rebuildLink"
        />
      </a-tab-pane>
      <a-tab-pane key="elements" tab="元素对象库">
        <ElementLibraryTab
            :elements="pageElements"
            :loading="elementLoading"
            @create="openCreateElement"
            @delete="removeElement"
            @edit="editElement"
        />
      </a-tab-pane>
      <a-tab-pane key="tags" tab="标签体系">
        <TagTab
            :loading="tagLoading"
            :tags="caseTags"
            @create="openCreateTag"
            @delete="removeTag"
            @edit="editTag"
            @batch-bind="openBatchBind"
        />
      </a-tab-pane>
      <a-tab-pane key="datasets" tab="测试数据集">
        <DataSetTab
            :data-sets="testDataSets"
            :loading="datasetLoading"
            @create="openCreateDataset"
            @delete="removeDataSet"
            @edit="editDataset"
        />
      </a-tab-pane>
    </a-tabs>

    <CreateCaseModal
        v-model:open="caseModalOpen"
        :initial="editingCase"
        :mode="caseModalMode"
        @submit="submitCase"
    />
    <CreateBusinessLinkModal v-model:open="linkModalOpen" :initial="editingLink" @submit="submitLink"/>
    <CreateElementModal v-model:open="elementModalOpen" :initial="editingElement" @submit="submitElement"/>
    <CreateTagModal v-model:open="tagModalOpen" :initial="editingTag" @submit="submitTag"/>
    <BatchBindTagModal
        v-model:open="batchBindModalOpen"
        :cases="cases"
        :tags="caseTags"
        @submit="submitBatchBind"
    />
    <CreateDataSetModal v-model:open="datasetModalOpen" :initial="editingDataset" @submit="submitDataset"/>
    <AiCaseGenerateModal v-model:open="aiGenerateOpen" @saved="loadCases"/>
    <ImportCaseModal v-model:open="importOpen" @imported="loadCases"/>
    <StepEditModal
        v-model:open="stepModalOpen"
        :element-options="elementOptions"
        :saving="stepSaving"
        :steps="stepEditorSteps"
        @save="saveSteps"
    />
    <CaseVersionDrawer
        v-model:open="versionDrawerOpen"
        :case-no="selectedCase?.caseNo"
        :loading="versionLoading"
        :versions="caseVersions"
        @rollback="rollbackVersion"
    />
  </div>
</template>

<style scoped>
.testcase-tabs :deep(.ant-tabs-nav) {
  margin-bottom: 16px;
}
</style>
