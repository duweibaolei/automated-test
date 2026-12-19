<!--
  失败原因标记弹窗
  收集手动标记的真实失败原因与补充说明并上报

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 标记对象
  target: FailedCaseDetail | null
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: MarkFailureForm]
}>()

const form = reactive(createMarkFailureForm())

watch(
    () => props.open,
    (open) => {
      if (!open) {
        return
      }
      Object.assign(form, createMarkFailureForm(props.target))
    },
)

function submit(): void {
  emit('submit', {reason: form.reason, remark: form.remark})
}
</script>

<template>
  <FormModal
      :open="open"
      :width="560"
      confirm-text="确认标记"
      destroy-on-close
      title="手动标记失败原因"
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm :fields="MARK_FAILURE_FIELDS" :model="form">
      <template #aiDisplay>
        <div class="ai-reference">{{ target?.aiRootCause }} · 置信度 {{ target?.aiConfidence }}%</div>
      </template>
    </SchemaForm>
    <p class="text-muted form-hint">手动标记数据将用于 AI 模型训练，提升自动判断准确率。</p>
  </FormModal>
</template>

<style scoped>
.ai-reference {
  padding: 8px 10px;
  font-size: 12px;
  line-height: 1.6;
  background: #f8fafc;
  border-radius: 6px;
}

.form-hint {
  font-size: 12px;
}
</style>
