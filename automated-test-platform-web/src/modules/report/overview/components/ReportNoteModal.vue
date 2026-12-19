<!--
  报告备注编辑弹窗
  编辑报告人工结论与备注并上报提交数据

  @Author ByDWL
-->
<script lang="ts" setup>
const open = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 当前报告
  report: TestReport | null
  // 提交中
  loading?: boolean
}>()

const emit = defineEmits<{
  submit: [ReportConclusionPayload]
}>()

const form = reactive(createReportNoteForm())

watch(
    () => open.value,
    (open) => {
      if (!open) {
        return
      }
      Object.assign(form, createReportNoteForm(props.report))
    },
    {immediate: true},
)

function submit(): void {
  emit('submit', {
    conclusion: form.conclusion.trim(),
    remark: form.remark.trim(),
  })
}
</script>

<template>
  <FormModal v-model:open="open" :submitting="loading" title="编辑报告备注" @submit="submit">
    <SchemaForm :fields="REPORT_NOTE_FIELDS" :model="form"/>
  </FormModal>
</template>
