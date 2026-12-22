<!--
  页面元素新增/编辑弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
import {createElementForm} from '../config'
import type {ElementFormState} from '../../shared/form-types'

const visible = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 编辑时的初始元素，空表示新增
  initial?: PageElement | null
}>()

const emit = defineEmits<{
  submit: [form: ElementFormState]
}>()

const isEdit = computed(() => Boolean(props.initial))
const title = computed(() => (isEdit.value ? '编辑页面元素' : '新增页面元素'))

const form = reactive<ElementFormState>(createElementForm())
const formRef = ref<SchemaFormExpose>()
const fields = computed(() => createElementFormFields(isEdit.value, form))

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
                elementCode: initial.elementCode,
                elementName: initial.elementName,
                pageName: initial.pageName,
                locatorType: initial.locatorType,
                locatorValue: initial.locatorValue,
                backupLocatorType: initial.backupLocatorType,
                backupLocatorValue: initial.backupLocatorValue ?? '',
                description: initial.description ?? '',
                status: initial.status,
              }
              : createElementForm(),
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
  emit('submit', {
    ...form,
    locatorValue: form.locatorValue.trim(),
    backupLocatorValue: form.backupLocatorValue.trim(),
    pageName: form.pageName.trim(),
  })
}
</script>

<template>
  <FormModal
      v-model:open="visible"
      :confirm-text="isEdit ? '保存修改' : '保存元素'"
      :title="title"
      :width="560"
      @submit="submit"
  >
    <SchemaForm ref="formRef" :fields="fields" :model="form" class="modal-form"/>
  </FormModal>
</template>

<style scoped>
/* 与原双列定位字段的 12px 栅格间距保持一致。 */
.modal-form :deep(.schema-form__grid) {
  column-gap: 12px;
}
</style>
