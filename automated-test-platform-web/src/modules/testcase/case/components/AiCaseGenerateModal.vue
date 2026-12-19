<!--
  AI 用例生成弹窗
  流程：填写页面信息 -> 预览 AI 草稿 -> 确认落库

  @Author ByDWL
-->
<script lang="ts" setup>
import {AI_CASE_GENERATE_FORM_FIELDS} from '../config'
import type {AiCaseGenerateFormState} from '../types'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{
  'update:open': [value: boolean]
  saved: []
}>()

const form = reactive<AiCaseGenerateFormState>({
  pageUrl: '',
  pageDescription: '',
  requirement: '',
  moduleName: '',
  maxCases: 5,
  scopeType: '' as ScopeType | '',
  scopePath: '',
})
const previewLoading = ref(false)
const confirmLoading = ref(false)
const result = ref<TestCaseGenerationResult | null>(null)
const mergeOpen = ref(false)
const mergeDraft = ref<GeneratedCaseDraft | null>(null)

function reset(): void {
  form.pageUrl = ''
  form.pageDescription = ''
  form.requirement = ''
  form.moduleName = ''
  form.maxCases = 5
  form.scopeType = ''
  form.scopePath = ''
  result.value = null
  mergeOpen.value = false
  mergeDraft.value = null
}

function close(): void {
  emit('update:open', false)
}

watch(
    () => props.open,
    (open) => {
      if (open) reset()
    },
)

function buildScopes(): CaseScopePayload[] | undefined {
  if (!form.scopeType || !form.scopePath.trim()) {
    return undefined
  }
  return [{scopeType: form.scopeType, scopePathPattern: form.scopePath.trim()}]
}

function validate(): boolean {
  if (!form.pageUrl.trim() || !form.pageDescription.trim() || !form.moduleName.trim()) {
    message.warning('页面地址、页面描述与模块名称不能为空')
    return false
  }
  return true
}

async function preview(): Promise<void> {
  if (!validate()) return
  previewLoading.value = true
  try {
    result.value = await generateTestCases({
      pageUrl: form.pageUrl.trim(),
      pageDescription: form.pageDescription.trim(),
      requirement: form.requirement.trim() || undefined,
      moduleName: form.moduleName.trim(),
      scopes: buildScopes(),
      maxCases: form.maxCases,
      preview: true,
    })
  } catch (error) {
    message.error(error instanceof Error ? error.message : 'AI 用例生成失败')
  } finally {
    previewLoading.value = false
  }
}

async function confirm(): Promise<void> {
  const drafts: GeneratedCaseDraft[] | undefined = result.value?.testCases
  if (!drafts?.length) {
    message.warning('请先生成预览草稿')
    return
  }
  confirmLoading.value = true
  try {
    const saved = await generateTestCases({
      pageUrl: form.pageUrl.trim(),
      pageDescription: form.pageDescription.trim(),
      requirement: form.requirement.trim() || undefined,
      moduleName: form.moduleName.trim(),
      scopes: buildScopes(),
      maxCases: form.maxCases,
      preview: false,
      generationSource: result.value?.source ?? undefined,
      testCases: drafts,
    })
    message.success(
        `已落库 ${saved.testCases.length} 条，跳过 ${saved.skipped.length} 条同名用例，建议更新 ${saved.suggestions?.length ?? 0} 条`,
    )
    emit('saved')
    close()
  } catch (error) {
    message.error(error instanceof Error ? error.message : '落库失败')
  } finally {
    confirmLoading.value = false
  }
}

// 打开对比合并弹窗
function openMerge(item: GeneratedCaseDraft): void {
  mergeDraft.value = item
  mergeOpen.value = true
}

// 合并完成后刷新列表并关闭生成弹窗
function handleMerged(): void {
  emit('saved')
  close()
}
</script>

<template>
  <a-modal :mask-closable="false" :open="props.open" title="AI 生成测试用例" width="860px" @cancel="close">
    <SchemaForm :fields="AI_CASE_GENERATE_FORM_FIELDS" :model="form"/>

    <div v-if="result" class="preview">
      <div class="preview__meta">
        来源：{{ result.source ?? 'unknown' }} / LLM：{{ result.llmStatus ?? 'unknown' }} / 跳过同名：{{
          result.skipped.length
        }}
        / 建议更新：{{ result.suggestions?.length ?? 0 }}
      </div>
      <a-card v-for="(item, index) in result.testCases" :key="`${item.name}-${index}`" size="small">
        <div class="preview__title">
          <span>{{ item.name }}</span>
          <a-tag v-if="item.conflictType && CONFLICT_LABELS[item.conflictType]" color="orange">
            {{ CONFLICT_LABELS[item.conflictType] }}
          </a-tag>
          <a-tag v-else-if="item.duplicate" color="orange">同名已存在</a-tag>
          <a-button v-if="canMerge(item)" size="small" type="link" @click="openMerge(item)">
            对比并合并
          </a-button>
        </div>
        <div v-if="item.steps.length" class="preview__steps">
          <div v-for="(step, stepIndex) in item.steps" :key="stepIndex">
            {{ stepIndex + 1 }}. {{ step.action }} {{ step.target || '' }}
            <span v-if="step.value">：{{ step.value }}</span>
          </div>
        </div>
        <div v-if="item.assertions.length" class="preview__assertions">
          断言：{{ item.assertions.join('；') }}
        </div>
      </a-card>
    </div>

    <template #footer>
      <a-button :disabled="confirmLoading" @click="close">取消</a-button>
      <a-button :loading="previewLoading" @click="preview">生成预览</a-button>
      <a-button :disabled="!result" :loading="confirmLoading" type="primary" @click="confirm">
        确认落库
      </a-button>
    </template>
  </a-modal>

  <AiCaseMergeModal v-model:open="mergeOpen" :draft="mergeDraft" @merged="handleMerged"/>
</template>

<style scoped>
.preview {
  max-height: 420px;
  overflow-y: auto;
}

.preview__meta {
  margin-bottom: 8px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}

.preview__title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  margin-bottom: 6px;
}

.preview__steps,
.preview__assertions {
  font-size: 12px;
  line-height: 1.8;
  color: rgba(0, 0, 0, 0.65);
}
</style>
