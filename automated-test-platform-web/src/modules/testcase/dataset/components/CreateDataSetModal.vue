<!--
  数据集新增/编辑弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
import {createDataSetForm} from '../config'
import type {DataSetFormState} from '../../shared/form-types'

const visible = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 编辑时的初始数据集，空表示新增
  initial?: TestDataSet | null
}>()

const emit = defineEmits<{
  submit: [form: DataSetFormState]
}>()

const isEdit = computed(() => Boolean(props.initial))
const title = computed(() => (isEdit.value ? '编辑测试数据集' : '新增测试数据集'))

const form = reactive<DataSetFormState>(createDataSetForm())
const formRef = ref<SchemaFormExpose>()

watch(
    () => visible.value,
    (open) => {
      if (!open) {
        return
      }
      const initial = props.initial
      Object.assign(
          form,
          initial
              ? {
                setName: initial.setName,
                description: initial.description ?? '',
                dataJson: initial.dataJson,
                source: initial.source,
              }
              : createDataSetForm(),
      )
      nextTick(() => formRef.value?.clearValidate())
    },
)

async function submit(): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  emit('submit', {...form})
}
</script>

<template>
  <FormModal
      v-model:open="visible"
      :confirm-text="isEdit ? '保存修改' : '保存数据集'"
      :title="title"
      :width="560"
      @submit="submit"
  >
    <SchemaForm ref="formRef" :fields="DATA_SET_FORM_FIELDS" :model="form"/>
  </FormModal>
</template>
