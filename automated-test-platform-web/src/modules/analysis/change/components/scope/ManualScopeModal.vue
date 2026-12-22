<!--
  人工新增影响范围弹窗
  职责：收集范围类型、名称、路径与新增原因，提交后由父级执行新增并刷新详情

  @Author ByDWL
-->
<script lang="ts" setup>
import type {FieldSchema} from '@/components/schema/types'
import type {ManualScopeFormState} from '../../config'

const open = defineModel<boolean>('open', {default: false})

defineProps<{
  // 提交中
  submitting: boolean
  // 表单字段（含范围类型选项）
  fields: FieldSchema<ManualScopeFormState>[]
  // 新增范围表单
  form: ManualScopeFormState
}>()

const emit = defineEmits<{
  submit: []
}>()
</script>

<template>
  <a-modal v-model:open="open" :confirm-loading="submitting" title="新增人工影响范围" @ok="emit('submit')">
    <SchemaForm :fields="fields" :model="form"/>
  </a-modal>
</template>
