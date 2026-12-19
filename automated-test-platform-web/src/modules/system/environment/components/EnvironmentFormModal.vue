<!--
  环境表单弹窗

  持有环境表单并上报表单数据，提交与提示由父级负责
  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 编辑中的环境，null 表示新增
  environment: EnvironmentItem | null
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: EnvironmentFormState]
}>()

const isEditing = computed(() => props.environment !== null)
const form = reactive<EnvironmentFormState>(createEnvironmentForm())
const formRef = ref<SchemaFormExpose>()
const fields = computed(() => createEnvironmentFormFields(isEditing.value))

watch(
    () => props.open,
    (open) => {
      if (open) {
        Object.assign(form, createEnvironmentForm(props.environment))
      }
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
      :confirm-text="isEditing ? '保存修改' : '创建环境'"
      :open="open"
      :submitting="submitting"
      :title="isEditing ? '编辑环境' : '新增环境'"
      :width="560"
      destroy-on-close
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm ref="formRef" :fields="fields" :model="form"/>
  </FormModal>
</template>
