<!--
  表单弹窗
  职责：统一开关同步、弹窗宽度、提交 loading 与取消/提交底部；
       表单校验和提交结果仍由调用方处理

  @Author ByDWL
-->

<script lang="ts" setup>
const props = withDefaults(
    defineProps<{
      // 是否显示
      open: boolean
      // 弹窗标题
      title: string
      // 弹窗宽度
      width?: string | number
      // 提交中
      submitting?: boolean
      // 是否禁用提交按钮
      submitDisabled?: boolean
      // 确认按钮文案
      confirmText?: string
      // 取消按钮文案
      cancelText?: string
      // 关闭时销毁子组件
      destroyOnClose?: boolean
      // 是否显示底部操作区
      showFooter?: boolean
    }>(),
    {
      width: 520,
      submitting: false,
      submitDisabled: false,
      confirmText: '确定',
      cancelText: '取消',
      destroyOnClose: false,
      showFooter: true,
    },
)

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: []
  cancel: []
}>()

defineOptions({inheritAttrs: false})

const visible = computed<boolean>({
  get: () => props.open,
  set: (value) => emit('update:open', value),
})

function close(): void {
  visible.value = false
  emit('cancel')
}

function handleModalCancel(): void {
  emit('cancel')
}
</script>

<template>
  <a-modal
      v-model:open="visible"
      :destroy-on-close="destroyOnClose"
      :footer="null"
      :title="title"
      :width="width"
      v-bind="$attrs"
      @cancel="handleModalCancel"
  >
    <slot/>
    <ModalFooter v-if="showFooter">
      <slot name="footer">
        <a-button @click="close">{{ cancelText }}</a-button>
        <a-button :disabled="submitDisabled" :loading="submitting" type="primary" @click="emit('submit')">
          <slot name="confirm">{{ confirmText }}</slot>
        </a-button>
      </slot>
    </ModalFooter>
  </a-modal>
</template>
