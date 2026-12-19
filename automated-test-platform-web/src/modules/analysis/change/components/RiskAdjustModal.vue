<!--
  风险等级调整弹窗
  职责：收集人工风险等级与调整原因，提交后由页面刷新详情

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 当前生效风险等级
  currentLevel?: RiskLevel
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: RiskAdjustForm]
}>()

const visible = computed<boolean>({
  get: () => props.open,
  set: (value) => emit('update:open', value),
})

const form = reactive(createRiskAdjustForm())

const currentMeta = computed(() => metaOfOrUnknown(RISK_LEVEL_META, props.currentLevel))

watch(
    () => props.open,
    (open) => {
      if (!open) {
        return
      }
      Object.assign(form, createRiskAdjustForm(props.currentLevel))
    },
)

function submit(): void {
  if (form.riskLevelManual === undefined) {
    message.warning('请选择风险等级')
    return
  }
  emit('submit', {
    riskLevelManual: form.riskLevelManual,
    riskAdjustReason: form.riskAdjustReason,
  })
}
</script>

<template>
  <a-modal v-model:open="visible" :confirm-loading="submitting" :width="520" title="调整风险等级" @ok="submit">
    <SchemaForm :fields="RISK_ADJUST_FIELDS" :model="form" class="modal-form">
      <template #currentLevel>
        <StatusTag :meta="currentMeta"/>
      </template>
    </SchemaForm>
  </a-modal>
</template>

<style scoped>
.modal-form {
  margin-top: 8px;
}
</style>
