<!--
  Git 仓库表单弹窗

  持有仓库表单并上报表单数据，提交与提示由父级负责
  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 编辑中的仓库，null 表示新增
  repository: GitRepositoryItem | null
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: GitRepositoryFormState]
}>()

const isEditing = computed(() => props.repository !== null)
const form = reactive<GitRepositoryFormState>(createGitRepositoryForm())
const formRef = ref<SchemaFormExpose>()
const fields = computed(() => createGitRepositoryFormFields(isEditing.value))

watch(
    () => props.open,
    (open) => {
      if (open) {
        Object.assign(form, createGitRepositoryForm(props.repository))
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
      :confirm-text="isEditing ? '保存修改' : '创建仓库'"
      :open="open"
      :submitting="submitting"
      :title="isEditing ? '编辑 Git 仓库' : '新增 Git 仓库'"
      :width="620"
      destroy-on-close
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm ref="formRef" :fields="fields" :model="form"/>
    <p class="text-muted secret-hint">凭证以加密方式存储，不回显明文</p>
    <template #confirm>
      <LinkOutlined/>
      {{ isEditing ? '保存修改' : '创建仓库' }}
    </template>
  </FormModal>
</template>

<style scoped>
.secret-hint {
  font-size: 12px;
}
</style>
