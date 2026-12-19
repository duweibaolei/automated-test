<!--
  环境变量标签页

  已对接真实后端动作：system.query、system.command（resource=envVariable）
  敏感变量的值由后端脱敏为 ******，编辑时留空表示不修改。
  @Author ByDWL
-->
<script lang="ts" setup>
const {
  loading,
  variables,
  pagination,
  filters,
  envOptions,
  envLabelOf,
  handleSearch,
  handleTableChange,
  handleEnvChange,
  modalOpen,
  form,
  isEditing,
  submitting,
  openCreateModal,
  openEditModal,
  submitForm,
  removeVariable,
  resetFilter,
} = useEnvVariables()

const formFields = computed(() => createVariableFormFields(isEditing.value, envOptions.value))
const filterFields = computed(() => createVariableFilterFields(envOptions.value))

const cellRenderers = {
  varKey: textCell<EnvironmentVariableItem>((record) => record.varKey, 'mono'),
  varValue: textCell<EnvironmentVariableItem>((record) => record.varValue, 'mono'),
  isSecret: tagCell<EnvironmentVariableItem>(
      (record) => (record.isSecret ? '是' : '否'),
      (record) => (record.isSecret ? 'red' : 'default'),
  ),
  envName: tagCell<EnvironmentVariableItem>(
      (record) => envLabelOf(record.envId),
      () => 'blue',
  ),
  updatedAt: displayCell<EnvironmentVariableItem>((record) => record.updatedAt, 'datetime', '—'),
}

function handleFilterChange(name: string): void {
  if (name === 'envFilter') {
    handleEnvChange()
  }
}
</script>

<template>
  <div>
    <FilterBar
        :fields="filterFields"
        :model="filters"
        :show-search="false"
        @change="handleFilterChange"
        @reset="resetFilter"
        @search="handleSearch"
    >
      <template #right>
        <ActionButton action="create" text="新增变量" @click="openCreateModal"/>
      </template>
    </FilterBar>

    <DataTable
        :cell-renderers="cellRenderers"
        :columns="ENV_VARIABLE_TABLE_COLUMNS"
        :data-source="variables"
        :loading="loading"
        :pagination="pagination"
        :scroll="{x: 1160}"
        empty-description="暂无环境变量（请先创建环境并添加变量）"
        @change="handleTableChange"
    >
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'action'">
          <ActionButton
              action="edit"
              size="small"
              type="link"
              @click="openEditModal(record as EnvironmentVariableItem)"
          />
          <DeleteAction
              show-icon
              title="确认删除该变量？"
              @confirm="removeVariable(record as EnvironmentVariableItem)"
          />
        </template>
      </template>
    </DataTable>

    <FormModal
        v-model:open="modalOpen"
        :submitting="submitting"
        :title="isEditing ? '编辑环境变量' : '新增环境变量'"
        :width="520"
        confirm-text="保存"
        destroy-on-close
        @submit="submitForm"
    >
      <SchemaForm :fields="formFields" :model="form"/>
    </FormModal>
  </div>
</template>
