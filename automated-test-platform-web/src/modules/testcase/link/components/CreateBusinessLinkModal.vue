<!--
  业务链路新增/编辑弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
import {CASE_SOURCE} from '@/constants/testcase'
import {createLinkForm} from '../config'
import type {LinkFormState} from '../../shared/form-types'

const visible = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 编辑时的初始链路，空表示新增
  initial?: BusinessLink | null
}>()

const emit = defineEmits<{
  submit: [form: LinkFormState]
}>()

const isEdit = computed(() => Boolean(props.initial))
const title = computed(() => (isEdit.value ? '编辑业务链路' : '新增业务链路'))

const form = reactive<LinkFormState>(createLinkForm())
const formRef = ref<SchemaFormExpose>()
const fields = computed(() => createLinkFormFields(isEdit.value))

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
                linkName: initial.linkName,
                description: initial.description ?? '',
                source: initial.source === CASE_SOURCE.AUTO ? CASE_SOURCE.AUTO : CASE_SOURCE.MANUAL,
                status: initial.status,
              }
              : createLinkForm(),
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
      :confirm-text="isEdit ? '保存修改' : '保存链路'"
      :title="title"
      :width="520"
      @submit="submit"
  >
    <SchemaForm ref="formRef" :fields="fields" :model="form"/>
  </FormModal>
</template>
