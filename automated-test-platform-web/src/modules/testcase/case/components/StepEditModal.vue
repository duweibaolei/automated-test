<!--
  用例步骤编辑弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 待编辑的步骤
  steps: CaseStep[]
  // 可选元素
  elementOptions: SelectOption<Id>[]
  // 保存中
  saving?: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  save: [steps: CaseStep[]]
}>()

const visible = computed<boolean>({
  get: () => props.open,
  set: (value) => emit('update:open', value),
})

// 编辑副本，打开时从入参复制
const draft = ref<CaseStep[]>([])

watch(
    () => props.open,
    (open) => {
      if (open) {
        draft.value = props.steps.map((step) => ({...step}))
      }
    },
)

// 提交编辑结果，顺序重排为 1..n
function submit(): void {
  emit(
      'save',
      draft.value.map((step, index) => ({...step, stepOrder: index + 1})),
  )
}
</script>

<template>
  <a-modal
      v-model:open="visible"
      :confirm-loading="saving"
      :width="1040"
      cancel-text="取消"
      destroy-on-close
      ok-text="保存"
      title="编辑用例步骤"
      @ok="submit"
  >
    <StepEditor v-model="draft" :element-options="elementOptions"/>
  </a-modal>
</template>
