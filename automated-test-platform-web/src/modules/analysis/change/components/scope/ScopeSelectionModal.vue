<!--
  圈选调整弹窗
  职责：展示目标范围名称与选入方向，收集调整原因后提交

  @Author ByDWL
-->
<script lang="ts" setup>
import type {ScopeSelectionFormState} from '../../config'
import {SCOPE_SELECTION_FORM_FIELDS} from '../../config'
import type {ScopeSelectionTarget} from './useAnalysisScope'

const open = defineModel<boolean>('open', {default: false})

defineProps<{
  // 提交中
  submitting: boolean
  // 圈选目标
  target: ScopeSelectionTarget | null
  // 调整原因表单
  form: ScopeSelectionFormState
}>()

const emit = defineEmits<{
  submit: []
}>()
</script>

<template>
  <a-modal v-model:open="open" :confirm-loading="submitting" title="调整圈选结果" @ok="emit('submit')">
    <p class="dialog-target">{{ target?.scopeName }}：{{ target?.selected ? '选入回归' : '取消选入' }}</p>
    <SchemaForm :fields="SCOPE_SELECTION_FORM_FIELDS" :model="form"/>
  </a-modal>
</template>
