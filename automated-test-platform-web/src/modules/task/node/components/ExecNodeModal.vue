<!--
  执行节点弹窗
  职责：收集节点地址、浏览器与并发配置，支持新增和编辑两种模式

  @Author ByDWL
-->
<script lang="ts" setup>
import {createExecNodeForm, createExecNodeFormFields} from '../config'

const props = defineProps<{
  // 是否显示
  open: boolean
  // 浏览器选项
  browserOptions: SelectOption<string>[]
  // 编辑中的节点，为空表示新增
  node?: ExecNode | null
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submit: [form: ExecNodeFormState]
  'test-connection': []
}>()

const visible = computed<boolean>({
  get: () => props.open,
  set: (value) => emit('update:open', value),
})

const form = reactive<ExecNodeFormState>(createExecNodeForm())
const fields = computed(() => createExecNodeFormFields(props.browserOptions))
const formRef = ref<SchemaFormExpose>()

const title = computed(() => (props.node ? '编辑执行节点' : '新增执行节点'))

// 打开弹窗时回填表单：编辑态使用节点数据，新增态使用默认值
watch(
    () => props.open,
    (open) => {
      if (!open) {
        return
      }
      const base = createExecNodeForm()
      Object.assign(
          form,
          props.node
              ? {
                ...base,
                nodeName: props.node.nodeName,
                nodeHost: props.node.nodeHost,
                nodePort: props.node.nodePort,
                browsers: [...props.node.browsers],
                maxConcurrency: props.node.maxConcurrency,
              }
              : base,
      )
    },
)

// 提交前统一校验，失败时停留在弹窗并定位到错误字段
async function submit(): Promise<void> {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  emit('submit', {...form, browsers: [...form.browsers]})
}
</script>

<template>
  <a-modal v-model:open="visible" :footer="null" :title="title" :width="560" destroy-on-close>
    <SchemaForm ref="formRef" :fields="fields" :model="form"/>
    <ModalFooter>
      <ActionButton :show-icon="false" action="default" text="连通性测试" @click="emit('test-connection')"/>
      <ActionButton :show-icon="false" action="default" text="保存节点" type="primary" @click="submit"/>
    </ModalFooter>
  </a-modal>
</template>
