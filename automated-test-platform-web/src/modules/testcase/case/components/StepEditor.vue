<!--
  用例步骤编排编辑器

  @Author ByDWL
-->
<script lang="ts" setup>
import {ACTION_TYPE} from '@/constants/testcase'

defineProps<{
  // 可选元素
  elementOptions: SelectOption<Id>[]
}>()

const steps = defineModel<CaseStep[]>({required: true})

const actionOptions = computed(() =>
    (Object.keys(ACTION_TYPE_META) as Array<keyof typeof ACTION_TYPE_META>).map((value) => ({
      value,
      label: ACTION_TYPE_META[value].label,
    })),
)

const assertOptions = computed(() =>
    (Object.keys(ASSERT_TYPE_META) as Array<keyof typeof ASSERT_TYPE_META>).map((value) => ({
      value,
      label: ASSERT_TYPE_META[value].label,
    })),
)

function addStep(): void {
  steps.value = [
    ...steps.value,
    {
      /* 临时 ID 仅用于前端差异识别，保存时据此走新增接口 */
      id: `new-${Date.now()}-${steps.value.length}`,
      stepOrder: steps.value.length + 1,
      elementId: undefined,
      actionType: ACTION_TYPE.CLICK,
      actionValue: '',
      assertType: undefined,
      assertValue: '',
      waitTimeout: 3000,
    },
  ]
}

function removeStep(index: number): void {
  steps.value = steps.value.filter((_, idx) => idx !== index).map((item, idx) => ({...item, stepOrder: idx + 1}))
}

function move(index: number, offset: -1 | 1): void {
  const target = index + offset
  if (target < 0 || target >= steps.value.length) {
    return
  }
  const next = [...steps.value]
  const [current] = next.splice(index, 1)
  next.splice(target, 0, current)
  steps.value = next.map((item, idx) => ({...item, stepOrder: idx + 1}))
}
</script>

<template>
  <div class="step-editor">
    <div v-for="(step, index) in steps" :key="step.id" class="step-row">
      <span class="step-index">{{ index + 1 }}</span>
      <div class="step-fields">
        <a-select
            v-model:value="step.elementId"
            :options="elementOptions"
            allow-clear
            class="field-element"
            option-filter-prop="label"
            placeholder="操作元素"
            show-search
        />
        <a-select v-model:value="step.actionType" :options="actionOptions" class="field-action"/>
        <a-input v-model:value="step.actionValue" class="field-value" placeholder="输入值"/>
        <a-select
            v-model:value="step.assertType"
            :options="assertOptions"
            allow-clear
            class="field-assert"
            placeholder="断言类型"
        />
        <a-input v-model:value="step.assertValue" class="field-assert-value" placeholder="断言值"/>
      </div>
      <div class="step-actions">
        <a-button :disabled="index === 0" size="small" type="text" @click="move(index, -1)">
          <template #icon>
            <ArrowUpOutlined/>
          </template>
        </a-button>
        <a-button :disabled="index === steps.length - 1" size="small" type="text" @click="move(index, 1)">
          <template #icon>
            <ArrowDownOutlined/>
          </template>
        </a-button>
        <a-button danger size="small" type="text" @click="removeStep(index)">
          <template #icon>
            <DeleteOutlined/>
          </template>
        </a-button>
      </div>
    </div>

    <a-button block class="add-step" type="dashed" @click="addStep">
      <template #icon>
        <PlusOutlined/>
      </template>
      添加新步骤
    </a-button>
  </div>
</template>

<style scoped>
.step-editor {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.step-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px;
  background: #f8fafc;
  border: 1px solid #eef2f7;
  border-radius: 8px;
}

.step-index {
  display: inline-flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  margin-top: 2px;
  font-size: 12px;
  font-weight: 600;
  color: #2563eb;
  background: #dbeafe;
  border-radius: 50%;
}

.step-fields {
  display: grid;
  flex: 1;
  grid-template-columns: 1.1fr 1fr 1fr 1fr 1fr;
  gap: 8px;
  min-width: 0;
}

.step-actions {
  display: flex;
  flex: none;
  gap: 2px;
}

.add-step {
  margin-top: 4px;
}

@media (max-width: 1200px) {
  .step-fields {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
