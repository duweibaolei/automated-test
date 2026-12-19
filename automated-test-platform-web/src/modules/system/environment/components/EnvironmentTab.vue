<!--
  环境配置标签页

  已对接真实后端动作：system.query、system.command（resource=environment）
  组件只负责模板渲染，请求编排与状态下沉到 useEnvironmentManagement。
  @Author ByDWL
-->
<script lang="ts" setup>
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'

const cellRenderers = {
  envCode: textCell<EnvironmentItem>((record) => record.envCode, 'mono'),
  baseUrl: textCell<EnvironmentItem>((record) => record.baseUrl, 'mono'),
  status: statusCell<EnvironmentItem>((record) => enableStatusMeta(record.status)),
  updatedAt: displayCell<EnvironmentItem>((record) => record.updatedAt, 'datetime', '—'),
}

const {
  loading,
  environments,
  pagination,
  filters,
  handleSearch,
  handleTableChange,
  modalOpen,
  editingEnvironment,
  submitting,
  openCreateModal,
  openEditModal,
  submitForm,
  toggleStatus,
  removeEnvironment,
} = useEnvironmentManagement()
</script>

<template>
  <div>
    <FilterBar
        :fields="ENVIRONMENT_FILTER_FIELDS"
        :model="filters"
        :show-reset="false"
        :show-search="false"
        show-refresh
        @refresh="handleSearch"
        @search="handleSearch"
    >
      <template #right>
        <ActionButton action="create" text="新增环境" @click="openCreateModal"/>
      </template>
    </FilterBar>

    <a-alert
        class="api-alert"
        description="环境分页、详情与创建、更新、删除统一使用 system.query、system.command，resource=environment。"
        message="本面板已对接真实后端接口"
        show-icon
        type="success"
    />

    <DataTable
        :cell-renderers="cellRenderers"
        :columns="ENVIRONMENT_TABLE_COLUMNS"
        :data-source="environments"
        :loading="loading"
        :pagination="pagination"
        :scroll="{x: 1080}"
        empty-description="暂无环境数据（请确认后端已启动并完成初始化）"
        @change="handleTableChange"
    >
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'action'">
          <ActionButton
              action="edit"
              size="small"
              type="link"
              @click="openEditModal(record as EnvironmentItem)"
          />
          <ActionButton
              :action="record.status === NUMERIC_FLAG_TRUE ? 'disable' : 'enable'"
              :show-icon="false"
              :text="record.status === NUMERIC_FLAG_TRUE ? '禁用' : '启用'"
              size="small"
              type="link"
              @click="toggleStatus(record as EnvironmentItem)"
          />
          <DeleteAction
              show-icon
              title="确认删除该环境？"
              @confirm="removeEnvironment(record as EnvironmentItem)"
          />
        </template>
      </template>
    </DataTable>

    <EnvironmentFormModal
        v-model:open="modalOpen"
        :environment="editingEnvironment"
        :submitting="submitting"
        @submit="submitForm"
    />
  </div>
</template>

<style scoped>
.api-alert {
  margin-bottom: 16px;
}
</style>
