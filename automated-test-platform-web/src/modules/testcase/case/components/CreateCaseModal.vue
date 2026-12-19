<!--
  用例新建/编辑弹窗

  @Author ByDWL
-->
<script lang="ts" setup>
import {createCaseForm, createScopeRow, SCOPE_TYPE_OPTIONS} from '../config'
import type {CaseFormState} from '../types'

const visible = defineModel<boolean>('open', {default: false})

const props = defineProps<{
  // 模式：新建或编辑
  mode: 'create' | 'edit'
  // 编辑时的初始用例
  initial: TestCaseDetail | null
}>()

const emit = defineEmits<{
  submit: [form: CaseFormState]
}>()

const form = reactive<CaseFormState>(createCaseForm())

const title = computed(() => (props.mode === 'edit' ? '编辑测试用例' : '新增测试用例'))
const fields = computed(() => createCaseFormFields(props.mode))

watch(
    () => visible.value,
    (open) => {
      if (!open) {
        return
      }
      const initial = props.initial
      Object.assign(
          form,
          initial
              ? {
                caseName: initial.caseName,
                moduleName: initial.moduleName,
                source: initial.source,
                priority: initial.priority,
                status: initial.status,
                preCondition: initial.preCondition ?? '',
                description: initial.description ?? '',
                scopes: (initial.scopeRelations ?? []).map((scope) => ({
                  scopeType: scope.scopeType,
                  scopePathPattern: scope.scopePathPattern,
                })),
              }
              : createCaseForm(),
      )
    },
)

// 追加一条覆盖范围
function addScope(): void {
  form.scopes.push(createScopeRow())
}

// 移除指定覆盖范围
function removeScope(index: number): void {
  form.scopes.splice(index, 1)
}

function submit(): void {
  emit('submit', {
    ...form,
    scopes: form.scopes.map((scope) => ({...scope})),
  })
}
</script>

<template>
  <FormModal v-model:open="visible" :title="title" :width="680" confirm-text="保存用例" @submit="submit">
    <SchemaForm :fields="fields" :model="form">
      <template #scopes>
        <div v-for="(scope, index) in form.scopes" :key="index" class="scope-row">
          <a-select v-model:value="scope.scopeType" :options="SCOPE_TYPE_OPTIONS" class="scope-type"/>
          <a-input
              v-model:value="scope.scopePathPattern"
              placeholder="精确路径或以 * 结尾的前缀，如 src/service/*"
          />
          <ActionButton
              :show-icon="false"
              action="default"
              danger
              text="移除"
              type="link"
              @click="removeScope(index)"
          />
        </div>
        <ActionButton
            :show-icon="false"
            action="default"
            block
            text="添加覆盖范围"
            type="dashed"
            @click="addScope"
        />
      </template>
    </SchemaForm>
  </FormModal>
</template>

<style scoped>
/* 保留原双列表单的 12 像素列间距 */
:deep(.schema-form__grid) {
  column-gap: 12px;
}

.scope-row {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}

.scope-type {
  flex: 0 0 150px;
}
</style>
