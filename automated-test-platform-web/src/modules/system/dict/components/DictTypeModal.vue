<!--
  字典类型新增编辑弹窗

  持有字典类型表单并上报表单数据，提交与提示由父级负责
  @Author ByDWL
-->
<script lang="ts" setup>
const props = defineProps<{
  // 是否显示
  open: boolean
  // 编辑中的字典类型，null 表示新增
  type: DictTypeItem | null
  // 提交中
  submitting: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: DictTypeFormState]
}>()

const isEditing = computed(() => props.type !== null)
const form = reactive<DictTypeFormState>(createDictTypeForm())

watch(
    () => props.open,
    (open) => {
      if (open) {
        Object.assign(form, createDictTypeForm(props.type))
      }
    },
)

function submit(): void {
  emit('submit', {...form})
}
</script>

<template>
  <FormModal
      :confirm-text="isEditing ? '保存修改' : '创建字典类型'"
      :open="open"
      :submitting="submitting"
      :title="isEditing ? '编辑字典类型' : '新增字典类型'"
      :width="520"
      destroy-on-close
      @submit="submit"
      @update:open="emit('update:open', $event)"
  >
    <SchemaForm :fields="DICT_TYPE_FORM_FIELDS" :model="form"/>
    <template #confirm>
      <TagsOutlined/>
      {{ isEditing ? '保存修改' : '创建字典类型' }}
    </template>
  </FormModal>
</template>
