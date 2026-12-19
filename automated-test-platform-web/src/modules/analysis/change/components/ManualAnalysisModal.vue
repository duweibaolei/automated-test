<!--
  手动发起分析弹窗
  职责：收集仓库、分支与提交区间，手动触发代码变更影响分析

  @Author ByDWL
-->
<script lang="ts" setup>
import {MANUAL_ANALYSIS_FORM_FIELDS} from '../config'

const visible = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 仓库选项（来自后端仓库接口）
  repoOptions: SelectOption<Id>[]
  // 仓库列表加载失败
  repoError: boolean
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  submit: [form: ManualAnalysisForm]
}>()

const form = reactive<ManualAnalysisForm>({
  repoId: undefined,
  branch: '',
  startCommitHash: '',
  endCommitHash: '',
  commitMessage: '',
  manualDescription: '',
})

const fields = computed<FieldSchema<ManualAnalysisForm>[]>(() =>
    MANUAL_ANALYSIS_FORM_FIELDS.map((field) =>
        field.name === 'repoId' ? {...field, options: props.repoOptions} : field,
    ),
)

watch(
    () => visible.value,
    (open) => {
      if (!open) {
        return
      }
      form.repoId = props.repoOptions[0]?.value
      form.branch = ''
      form.startCommitHash = ''
      form.endCommitHash = ''
      form.commitMessage = ''
      form.manualDescription = ''
    },
)

function submit(): void {
  emit('submit', {...form})
}
</script>

<template>
  <FormModal
      v-model:open="visible"
      :submitting="submitting"
      :width="560"
      title="手动发起代码影响分析"
      @submit="submit"
  >
    <a-alert
        v-if="repoError"
        class="modal-alert"
        message="仓库列表加载失败，请关闭弹窗后重试"
        show-icon
        type="error"
    />
    <a-alert
        v-else-if="repoOptions.length === 0"
        class="modal-alert"
        message="暂无可用 Git 仓库，请先在系统设置中配置并启用仓库"
        show-icon
        type="warning"
    />
    <SchemaForm :fields="fields" :model="form" class="modal-form"/>
  </FormModal>
</template>

<style scoped>
.modal-form {
  margin-top: 8px;
}

.modal-alert {
  margin-bottom: 12px;
}
</style>
