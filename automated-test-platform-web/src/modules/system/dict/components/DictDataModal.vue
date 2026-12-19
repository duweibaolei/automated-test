<!--
  字典数据新增弹窗

  持有字典数据表单并上报表单数据，后端仅支持新增/删除，不提供编辑
  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 所属字典类型名称
  typeName: string
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: DictDataFormState]
}>()

const form = reactive<DictDataFormModel>({...createDictDataForm(), typeName: props.typeName})

watch(
    () => props.open,
    (open) => {
      if (open) {
        Object.assign(form, createDictDataForm(), {typeName: props.typeName})
      }
    },
)

watch(
    () => props.typeName,
    (typeName) => {
      form.typeName = typeName
    },
)

function submit(): void {
  const payload: DictDataFormState = {
    dictLabel: form.dictLabel,
    dictValue: form.dictValue,
    sort: form.sort,
    status: form.status,
    remark: form.remark,
  }
  emit('submit', {...payload})
}
</script>

<template>
  <FormModal
      :open="open"
      :submitting="submitting"
      :width="520"
      confirm-text="保存数据项"
      destroy-on-close
      title="新增字典数据"
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm :fields="DICT_DATA_FORM_FIELDS" :model="form"/>
  </FormModal>
</template>
