<!--
  语义操作按钮
  职责：统一常用操作的图标、类型、尺寸与提示，点击事件和按钮属性继续透传

  @Author ByDWL
-->

<script lang="ts" setup>
import {
  DownloadOutlined,
  EditOutlined,
  EyeOutlined,
  ImportOutlined,
  PlayCircleOutlined,
  PlusOutlined,
  ReloadOutlined,
  SearchOutlined,
  SyncOutlined,
} from '@ant-design/icons-vue'

const props = withDefaults(
    defineProps<{
      // 操作类型，决定默认图标和按钮类型
      action?: ActionKind
      // 按钮文案；也可通过默认插槽完全覆盖
      text?: string
      // 是否显示操作图标，关闭后保留纯文字操作
      showIcon?: boolean
      // 仅显示图标
      iconOnly?: boolean
      // 提示文案；iconOnly 时默认使用 text
      tooltip?: string
      // 是否可见，用于承接页面已有权限判断
      visible?: boolean
      // 加载中
      loading?: boolean
      // 禁用
      disabled?: boolean
      // 危险操作样式
      danger?: boolean
      // 原生按钮类型，不传时按 action 决定
      type?: 'primary' | 'default' | 'link' | 'text' | 'dashed'
      // 按钮尺寸
      size?: 'large' | 'middle' | 'small'
    }>(),
    {
      action: 'default',
      text: undefined,
      showIcon: true,
      iconOnly: false,
      tooltip: undefined,
      visible: true,
      loading: false,
      disabled: false,
      danger: false,
      type: undefined,
      size: 'middle',
    },
)

const emit = defineEmits<{
  click: [event: MouseEvent]
}>()

const slots = useSlots()

defineOptions({inheritAttrs: false})

const actionIcons: Record<ActionKind, unknown> = {
  create: PlusOutlined,
  refresh: ReloadOutlined,
  reset: ReloadOutlined,
  search: SearchOutlined,
  edit: EditOutlined,
  view: EyeOutlined,
  import: ImportOutlined,
  export: DownloadOutlined,
  execute: PlayCircleOutlined,
  enable: SyncOutlined,
  disable: SyncOutlined,
  default: undefined,
}

const actionText: Partial<Record<ActionKind, string>> = {
  create: '新增',
  refresh: '刷新',
  reset: '重置',
  search: '搜索',
  edit: '编辑',
  view: '查看',
  import: '导入',
  export: '导出',
  execute: '执行',
  enable: '启用',
  disable: '禁用',
}

const buttonType = computed(() => props.type ?? (props.action === 'create' ? 'primary' : 'default'))
const buttonText = computed(() => props.text ?? actionText[props.action])
const tooltipText = computed(() => props.tooltip ?? (props.iconOnly ? buttonText.value : undefined))
// 当前操作对应的图标组件，未配置图标时为 undefined
const actionIcon = computed(() => actionIcons[props.action])
const hasIcon = computed(() => props.showIcon && Boolean(slots.icon || actionIcon.value))
</script>

<template>
  <a-tooltip v-if="visible && tooltipText" :title="tooltipText">
    <a-button
        :danger="danger"
        :disabled="disabled"
        :loading="loading"
        :size="size"
        :type="buttonType"
        v-bind="$attrs"
        @click="emit('click', $event)"
    >
      <template v-if="hasIcon" #icon>
        <slot name="icon">
          <component :is="actionIcon" v-if="actionIcon"/>
        </slot>
      </template>
      <slot v-if="!iconOnly">{{ buttonText }}</slot>
    </a-button>
  </a-tooltip>
  <a-button
      v-else-if="visible"
      :danger="danger"
      :disabled="disabled"
      :loading="loading"
      :size="size"
      :type="buttonType"
      v-bind="$attrs"
      @click="emit('click', $event)"
  >
    <template v-if="hasIcon" #icon>
      <slot name="icon">
        <component :is="actionIcon" v-if="actionIcon"/>
      </slot>
    </template>
    <slot v-if="!iconOnly">{{ buttonText }}</slot>
  </a-button>
</template>
