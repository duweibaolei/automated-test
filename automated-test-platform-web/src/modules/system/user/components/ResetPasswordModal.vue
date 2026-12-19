<!--
  重置密码弹窗

  收集并校验新密码，向上抛出密码值
  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 目标用户名
  username: string
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [password: string]
}>()

const form = reactive<ResetPasswordFormState>({password: ''})

watch(
    () => props.open,
    (open) => {
      if (open) {
        form.password = ''
      }
    },
)

function submit(): void {
  if (form.password.length < 6) {
    message.warning('新密码长度至少 6 位')
    return
  }
  emit('submit', form.password)
}
</script>

<template>
  <FormModal
      :open="open"
      :submitting="submitting"
      :title="`重置密码 — ${username}`"
      :width="460"
      confirm-text="确认重置"
      destroy-on-close
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm :fields="RESET_PASSWORD_FIELDS" :model="form"/>
    <p class="text-muted">密码由后端加密存储，重置后旧密码立即失效。</p>
  </FormModal>
</template>
