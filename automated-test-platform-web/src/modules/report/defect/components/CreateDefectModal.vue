<!--
  录入/编辑缺陷弹窗
  录入时收集缺陷标题、严重程度、关联用例与提交信息；编辑时回填标题、等级与描述

  @Author ByDWL
-->
<script lang="ts" setup>
import type {DefectFormModel} from '../config'
import {createDefectFormFields} from '../config'

const props = defineProps<{
  // 是否显示
  open: boolean
  // 弹窗模式：录入或编辑
  mode?: 'create' | 'edit'
  // 编辑目标缺陷
  target?: DefectRecord | null
  // 可关联用例
  caseOptions: SelectOption<string>[]
  // 可关联提交
  commitOptions: SelectOption<string>[]
  // 默认关联用例
  initialCaseNo?: string
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: CreateDefectForm]
}>()

const isEdit = computed(() => props.mode === 'edit' && props.target != null)
const title = computed(() => (isEdit.value ? '编辑缺陷信息' : '录入缺陷信息（初始状态：待解决）'))

const form = reactive<DefectFormModel>({
  title: '',
  severity: 'major',
  caseNo: props.initialCaseNo ?? props.caseOptions[0]?.value ?? '',
  commitId: props.commitOptions[0]?.value ?? '',
  description: '',
  statusText: '待解决（提测后自动流转为待解决）',
})

const fields = computed(() => createDefectFormFields(isEdit.value, props.caseOptions, props.commitOptions))

// 当前状态只用于禁用展示，不进入缺陷提交结构
watch(
    () => [props.open, isEdit.value, props.target?.status] as const,
    () => {
      form.statusText = isEdit.value
          ? props.target
              ? metaOf(DEFECT_STATUS_META, props.target.status).label
              : ''
          : '待解决（提测后自动流转为待解决）'
    },
    {immediate: true},
)

watch(
    () => props.open,
    (open) => {
      if (!open) {
        return
      }
      if (isEdit.value && props.target) {
        form.title = props.target.defectTitle
        form.severity = props.target.severity
        form.caseNo = props.target.caseNo ?? ''
        form.commitId = ''
        form.description = props.target.description ?? ''
        return
      }
      form.title = ''
      form.severity = 'major'
      form.caseNo = props.initialCaseNo ?? props.caseOptions[0]?.value ?? ''
      form.commitId = props.commitOptions[0]?.value ?? ''
      form.description = ''
    },
)

function submit(): void {
  const {statusText: _statusText, ...payload} = form
  emit('submit', {...payload})
}
</script>

<template>
  <FormModal
      :confirm-text="isEdit ? '保存修改' : '提交缺陷（状态：待解决）'"
      :open="open"
      :title="title"
      :width="620"
      destroy-on-close
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm :fields="fields" :model="form"/>
  </FormModal>
</template>
