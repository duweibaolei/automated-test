<!--
  创建/编辑任务弹窗
  职责：收集任务名称、用例范围与执行参数，支持保存为待执行或立即执行

  @Author ByDWL
-->
<script lang="ts" setup>
import {createTaskForm, createTaskFormFields} from '../config'

const props = defineProps<{
  // 是否显示
  open: boolean
  // 可选用例
  caseOptions: TaskCaseOption[]
  // 执行环境选项
  envOptions: SelectOption<Id>[]
  // 浏览器选项
  browserOptions: SelectOption<string>[]
  // 并发数选项
  concurrencyOptions: SelectOption<number>[]
  // 重试次数选项
  retryOptions: SelectOption<number>[]
  // CRON 预设
  cronPresets: SelectOption<string>[]
  // 弹窗模式：创建或编辑
  mode?: 'create' | 'edit'
  // 编辑时的回填表单
  initialForm?: TaskFormState | null
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: TaskFormState, runNow: boolean]
}>()

const visible = computed<boolean>({
  get: () => props.open,
  set: (value) => emit('update:open', value),
})

const form = reactive<TaskFormState>({
  ...createTaskForm(props.envOptions, props.cronPresets),
})
const formRef = ref<SchemaFormExpose>()

const isEdit = computed(() => props.mode === 'edit')

const fields = computed(() =>
    createTaskFormFields(
        isEdit.value,
        props.envOptions,
        props.browserOptions,
        props.concurrencyOptions,
        props.retryOptions,
        props.caseOptions,
        props.cronPresets,
    ),
)

// 重置表单：编辑回填，创建取默认值
function resetForm(): void {
  const next =
      isEdit.value && props.initialForm
          ? {...props.initialForm, caseIds: [...props.initialForm.caseIds]}
          : createTaskForm(props.envOptions, props.cronPresets)
  Object.assign(form, next)
}

watch(
    () => props.open,
    (open) => {
      if (open) {
        resetForm()
      }
    },
)

watch(
    () => form.scheduled,
    (scheduled) => {
      if (scheduled && !form.cronExpression) {
        form.cronExpression = props.cronPresets[0]?.value ?? ''
      }
    },
)

watch(
    () => props.envOptions,
    (options) => {
      if (!form.envId) {
        form.envId = options[0]?.value
      }
    },
    {immediate: true},
)

// 提交前统一校验，失败时停留在弹窗并定位到错误字段
async function submit(runNow: boolean): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  emit('submit', {...form, caseIds: [...form.caseIds]}, runNow)
}
</script>

<template>
  <a-modal
      v-model:open="visible"
      :footer="null"
      :title="isEdit ? '编辑测试任务' : '手动创建测试任务'"
      :width="680"
      destroy-on-close
  >
    <SchemaForm ref="formRef" :fields="fields" :model="form"/>
    <ModalFooter>
      <a-button @click="visible = false">取消</a-button>
      <template v-if="isEdit">
        <a-button type="primary" @click="submit(false)">保存</a-button>
      </template>
      <template v-else>
        <a-button @click="submit(false)">保存为待执行</a-button>
        <a-button type="primary" @click="submit(true)">保存并立即执行</a-button>
      </template>
    </ModalFooter>
  </a-modal>
</template>
