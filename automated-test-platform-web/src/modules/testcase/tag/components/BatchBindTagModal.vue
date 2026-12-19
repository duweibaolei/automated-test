<!--
  标签批量绑定弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
import type {BatchBindTagFormState} from '../config'
import {createBatchBindTagFields} from '../config'

const visible = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 可选用例（当前页）
  cases: TestCase[]
  // 可选标签
  tags: CaseTag[]
}>()

const emit = defineEmits<{
  submit: [payload: { caseIds: Id[]; tagIds: Id[] }]
}>()

const form = reactive<BatchBindTagFormState>({caseIds: [], tagIds: []})

const caseOptions = computed<SelectOption<Id>[]>(() =>
    props.cases.map((item) => ({
      value: item.id,
      label: `${item.caseNo} ${item.caseName}`,
    })),
)
const tagOptions = computed<SelectOption<Id>[]>(() => props.tags.map((item) => ({value: item.id, label: item.tagName})))
const fields = computed(() => createBatchBindTagFields(caseOptions.value, tagOptions.value))

watch(
    () => visible.value,
    (open) => {
      if (open) {
        form.caseIds = []
        form.tagIds = []
      }
    },
)

function submit(): void {
  emit('submit', {caseIds: [...form.caseIds], tagIds: [...form.tagIds]})
}
</script>

<template>
  <FormModal
      v-model:open="visible"
      :submit-disabled="!form.caseIds.length || !form.tagIds.length"
      :width="560"
      confirm-text="绑定"
      title="批量绑定标签"
      @submit="submit"
  >
    <SchemaForm :fields="fields" :model="form"/>
    <div class="text-muted">追加绑定，重复绑定不会产生重复关联；如需替换请先在用例详情中清空标签。</div>
  </FormModal>
</template>
