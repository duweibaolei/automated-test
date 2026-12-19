<!--
  角色表单弹窗

  持有角色表单并上报表单数据，提交与提示由父级负责
  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 编辑中的角色，null 表示新增
  role: RoleItem | null
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: RoleFormState]
}>()

const isEditing = computed(() => props.role !== null)
const form = reactive<RoleFormState>(createRoleForm())
const formRef = ref<SchemaFormExpose>()
const fields = computed(() => createRoleFormFields(isEditing.value))

watch(
    () => props.open,
    (open) => {
      if (open) {
        Object.assign(form, createRoleForm(props.role))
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
      :confirm-text="isEditing ? '保存修改' : '创建角色'"
      :open="open"
      :submitting="submitting"
      :title="isEditing ? '编辑角色' : '新增角色'"
      :width="520"
      destroy-on-close
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm ref="formRef" :fields="fields" :model="form"/>
  </FormModal>
</template>
