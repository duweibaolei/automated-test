<!--
  用户表单弹窗

  持有用户表单并上报表单数据，提交与提示由父级负责
  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 编辑中的用户，null 表示新增
  user: UserItem | null
  // 角色选项
  roleOptions: SelectOption<Id>[]
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: UserFormState]
}>()

const isEditing = computed(() => props.user !== null)
const form = reactive<UserFormState>(createUserForm())
const formRef = ref<SchemaFormExpose>()
const fields = computed(() => createUserFormFields(isEditing.value, props.roleOptions))

watch(
    () => props.open,
    (open) => {
      if (open) {
        Object.assign(form, createUserForm(props.user))
      }
    },
)

async function submit(): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  emit('submit', {...form, roleIds: [...form.roleIds]})
}
</script>

<template>
  <FormModal
      :confirm-text="isEditing ? '保存修改' : '创建用户'"
      :open="open"
      :submitting="submitting"
      :title="isEditing ? '编辑用户' : '新增用户'"
      :width="560"
      destroy-on-close
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm ref="formRef" :fields="fields" :model="form"/>
    <a-alert
        v-if="isEditing"
        message="后端 UpdateUserCommand 仅支持姓名、邮箱、头像与状态更新；用户名与角色不支持在此修改。"
        show-icon
        type="info"
    />
  </FormModal>
</template>
