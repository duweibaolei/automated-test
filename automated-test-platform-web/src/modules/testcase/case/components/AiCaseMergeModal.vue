<!--
  AI 用例对比合并弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
import {AI_CASE_MERGE_FORM_FIELDS} from '../config'
import type {AiCaseMergeFormState} from '../types'

const props = defineProps<{
  // 是否打开
  open: boolean
  // 待合并的 AI 草稿，需带 existingCaseId
  draft: GeneratedCaseDraft | null
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  merged: []
}>()

const loading = ref(false)
const submitting = ref(false)
const existing = ref<TestCaseDetail | null>(null)
const aiSteps = ref<MergeCaseStepPayload[]>([])
const keptStepIds = ref<string[]>([])
const adoptedStepIndexes = ref<number[]>([])

const form = reactive<AiCaseMergeFormState>({
  caseName: '',
  priority: 'P2' as CasePriority,
  description: '',
  preCondition: '',
})

// AI 步骤展示文案
function aiStepText(step: MergeCaseStepPayload, index: number): string {
  const parts = [`${index + 1}.`, step.actionType]
  if (step.actionValue) {
    parts.push(step.actionValue)
  }
  if (step.assertType) {
    parts.push(`断言 ${step.assertType}：${step.assertValue ?? ''}`)
  }
  return parts.join(' ')
}

// 加载已有用例详情
async function loadExisting(): Promise<void> {
  const caseId = props.draft?.existingCaseId
  if (!caseId) {
    existing.value = null
    return
  }
  loading.value = true
  try {
    const detail = await getTestCase(caseId)
    existing.value = detail
    form.caseName = detail.caseName
    form.priority = detail.priority
    form.description = detail.description ?? ''
    form.preCondition = detail.preCondition ?? ''
    keptStepIds.value = (detail.steps ?? []).map((step) => String(step.id))
  } catch (error) {
    message.error(error instanceof Error ? error.message : '加载用例详情失败')
    existing.value = null
  } finally {
    loading.value = false
  }
}

watch(
    () => props.open,
    (open) => {
      if (!open) {
        return
      }
      existing.value = null
      aiSteps.value = toAiStepPayloads(props.draft ?? {name: '', steps: [], assertions: []})
      adoptedStepIndexes.value = []
      keptStepIds.value = []
      void loadExisting()
    },
)

function close(): void {
  emit('update:open', false)
}

async function submit(): Promise<void> {
  const detail = existing.value
  if (!detail) {
    message.warning('用例详情尚未加载完成')
    return
  }
  if (!form.caseName.trim()) {
    message.warning('用例名称不能为空')
    return
  }
  const keptSteps = (detail.steps ?? []).filter((step) => keptStepIds.value.includes(String(step.id)))
  const adoptedSteps = aiSteps.value.filter((_, index) => adoptedStepIndexes.value.includes(index))
  submitting.value = true
  try {
    await mergeGeneratedCase(detail.id, buildMergePayload(detail.version, form, keptSteps, adoptedSteps))
    message.success(`已合并 AI 建议到用例 ${detail.caseNo}`)
    emit('merged')
    close()
  } catch (error) {
    message.error(error instanceof Error ? error.message : '合并失败')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <a-modal :mask-closable="false" :open="props.open" title="对比并合并 AI 建议" width="880px" @cancel="close">
    <a-spin :spinning="loading">
      <template v-if="existing">
        <div class="merge__meta">
          现有用例 {{ existing.caseNo }} · 来源 {{ existing.source }} · 版本 v{{ existing.version }}
        </div>
        <SchemaForm :fields="AI_CASE_MERGE_FORM_FIELDS" :model="form"/>

        <div class="merge__section">
          <div class="merge__title">现有步骤（勾选保留）</div>
          <div v-if="!existing.steps?.length" class="merge__empty">暂无现有步骤</div>
          <a-checkbox-group v-model:value="keptStepIds" class="merge__group">
            <div v-for="step in existing.steps || []" :key="step.id" class="merge__row">
              <a-checkbox :value="String(step.id)">
                {{ step.stepOrder }}. {{ step.actionType }}
                <span v-if="step.actionValue">：{{ step.actionValue }}</span>
                <span v-if="step.assertType">断言 {{ step.assertType }}：{{ step.assertValue }}</span>
              </a-checkbox>
            </div>
          </a-checkbox-group>
        </div>

        <div class="merge__section">
          <div class="merge__title">AI 建议步骤（勾选采用，追加在保留步骤之后）</div>
          <div v-if="!aiSteps.length" class="merge__empty">AI 未返回步骤</div>
          <a-checkbox-group v-model:value="adoptedStepIndexes" class="merge__group">
            <div v-for="(step, index) in aiSteps" :key="index" class="merge__row">
              <a-checkbox :value="index">
                {{ aiStepText(step, index) }}
              </a-checkbox>
            </div>
          </a-checkbox-group>
        </div>
      </template>
      <a-empty v-else-if="!loading" description="未能加载现有用例"/>
    </a-spin>

    <template #footer>
      <a-button :disabled="submitting" @click="close">取消</a-button>
      <a-button :disabled="!existing" :loading="submitting" type="primary" @click="submit"> 确认合并</a-button>
    </template>
  </a-modal>
</template>

<style scoped>
.merge__meta {
  margin-bottom: 8px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}

.merge__section {
  margin-top: 12px;
}

.merge__title {
  font-weight: 600;
  margin-bottom: 6px;
}

.merge__row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  line-height: 2;
}

.merge__group {
  display: flex;
  flex-direction: column;
}

.merge__empty {
  font-size: 12px;
  color: rgba(0, 0, 0, 0.45);
}
</style>
