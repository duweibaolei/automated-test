<!--
  生成回归任务弹窗
  职责：按当前分析已圈选用例创建待执行回归任务，不自动触发执行

  @Author ByDWL
-->
<script lang="ts" setup>
import {REGRESSION_TASK_NAME_MAX_LENGTH} from '@/constants/task'
import type {RegressionTaskFormState} from '../config'
import {REGRESSION_TASK_FORM_FIELDS} from '../config'

const visible = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 提交中
  submitting: boolean
  // 当前分析编号，用于生成默认任务名
  analysisNo?: string
}>()

const emit = defineEmits<{
  submit: [taskName: string]
}>()

const form = reactive<RegressionTaskFormState>({taskName: ''})

watch(
    () => visible.value,
    (open) => {
      if (open) {
        form.taskName = props.analysisNo ? `${props.analysisNo} 回归任务` : ''
      }
    },
)

function submit(): void {
  if (form.taskName.length > REGRESSION_TASK_NAME_MAX_LENGTH) {
    message.warning(`任务名称不能超过 ${REGRESSION_TASK_NAME_MAX_LENGTH} 个字符`)
    return
  }
  emit('submit', form.taskName)
}
</script>

<template>
  <FormModal
      v-model:open="visible"
      :submitting="submitting"
      :width="480"
      confirm-text="创建任务"
      title="生成回归任务"
      @submit="submit"
  >
    <a-alert
        class="modal-tip"
        message="将按该分析已圈选的用例创建待执行任务，不会自动触发执行。"
        show-icon
        type="info"
    />
    <SchemaForm :fields="REGRESSION_TASK_FORM_FIELDS" :model="form" class="modal-form"/>
  </FormModal>
</template>

<style scoped>
.modal-tip {
  margin-bottom: 12px;
}

.modal-form {
  margin-top: 8px;
}
</style>
