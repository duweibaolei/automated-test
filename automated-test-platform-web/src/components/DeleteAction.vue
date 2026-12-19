<!--
  删除操作
  职责：统一删除确认气泡、危险链接按钮与确认事件

  @Author ByDWL
-->

<script lang="ts" setup>
withDefaults(
    defineProps<{
      // 确认提示文案
      title: string
      // 确认按钮文案
      okText?: string
      // 取消按钮文案
      cancelText?: string
      // 是否显示删除图标
      showIcon?: boolean
      // 是否只显示图标
      iconOnly?: boolean
      // 是否禁用删除
      disabled?: boolean
    }>(),
    {
      okText: undefined,
      cancelText: undefined,
      showIcon: false,
      iconOnly: false,
      disabled: false,
    },
)

const emit = defineEmits<{
  confirm: []
}>()
</script>

<template>
  <a-popconfirm
      :cancel-text="cancelText"
      :disabled="disabled"
      :ok-text="okText"
      :title="title"
      @confirm="emit('confirm')"
  >
    <a-button :disabled="disabled" danger size="small" type="link">
      <template v-if="showIcon" #icon>
        <DeleteOutlined/>
      </template>
      <slot v-if="!iconOnly">删除</slot>
    </a-button>
  </a-popconfirm>
</template>
