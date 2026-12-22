<!--
  标签新增/编辑弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
import {createTagForm} from '../config'
import type {TagFormState} from '../../shared/form-types'

const visible = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 编辑时的初始标签，空表示新增
  initial?: CaseTag | null
}>()

const emit = defineEmits<{
  submit: [form: TagFormState]
}>()

const isEdit = computed(() => Boolean(props.initial))
const title = computed(() => (isEdit.value ? '编辑标签' : '新增标签'))

const form = reactive<TagFormState>(createTagForm())
const formRef = ref<SchemaFormExpose>()

watch(
    () => visible.value,
    (open) => {
      if (!open) {
        return
      }
      const initial = props.initial
      Object.assign(form, initial ? {tagName: initial.tagName, tagColor: initial.tagColor} : createTagForm())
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
      :confirm-text="isEdit ? '保存修改' : '保存标签'"
      :title="title"
      :width="440"
      @submit="submit"
  >
    <SchemaForm ref="formRef" :fields="TAG_FORM_FIELDS" :model="form"/>
  </FormModal>
</template>
