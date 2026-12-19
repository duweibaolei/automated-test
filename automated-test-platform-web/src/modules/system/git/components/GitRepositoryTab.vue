<!--
  Git 仓库标签页

  已对接真实后端动作：system.query、system.command（resource=gitRepository）
  组件只负责模板渲染，请求编排与状态下沉到 useGitRepository。
  @Author ByDWL
-->
<script lang="ts" setup>
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'

const cellRenderers = {
  repoUrl: textCell<GitRepositoryItem>((record) => record.repoUrl, 'mono'),
  branchDefault: tagCell<GitRepositoryItem>(
      (record) => `🌿 ${record.branchDefault}`,
      () => undefined,
  ),
  credentialType: tagCell<GitRepositoryItem>(
      (record) => credentialLabel(record.credentialType),
      () => 'blue',
  ),
  webhookUrl: tagCell<GitRepositoryItem>(
      (record) => (record.webhookUrl ? '已配置' : '未配置'),
      (record) => (record.webhookUrl ? 'green' : undefined),
  ),
  status: statusCell<GitRepositoryItem>((record) => enableStatusMeta(record.status)),
  updatedAt: displayCell<GitRepositoryItem>((record) => record.updatedAt, 'datetime', '—'),
}

const {
  loading,
  repositories,
  pagination,
  filters,
  handleSearch,
  handleTableChange,
  modalOpen,
  editingRepository,
  submitting,
  openCreateModal,
  openEditModal,
  submitForm,
  toggleStatus,
  removeRepository,
} = useGitRepository()
</script>

<template>
  <div>
    <FilterBar
        :fields="GIT_REPOSITORY_FILTER_FIELDS"
        :model="filters"
        :show-reset="false"
        :show-search="false"
        show-refresh
        @refresh="handleSearch"
        @search="handleSearch"
    >
      <template #right>
        <ActionButton action="create" text="新增仓库" @click="openCreateModal"/>
      </template>
    </FilterBar>

    <a-alert
        class="api-alert"
        description="仓库查询与维护使用 system.query、system.command，resource=gitRepository。凭证字段仅写入，接口不会回显明文。"
        message="本面板已对接真实后端接口"
        show-icon
        type="success"
    />

    <DataTable
        :cell-renderers="cellRenderers"
        :columns="GIT_REPOSITORY_TABLE_COLUMNS"
        :data-source="repositories"
        :loading="loading"
        :pagination="pagination"
        :scroll="{x: 1200}"
        empty-description="暂无 Git 仓库（请确认后端已启动并完成初始化）"
        @change="handleTableChange"
    >
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'action'">
          <ActionButton
              action="edit"
              size="small"
              type="link"
              @click="openEditModal(record as GitRepositoryItem)"
          />
          <ActionButton
              :action="record.status === NUMERIC_FLAG_TRUE ? 'disable' : 'enable'"
              :show-icon="false"
              :text="record.status === NUMERIC_FLAG_TRUE ? '禁用' : '启用'"
              size="small"
              type="link"
              @click="toggleStatus(record as GitRepositoryItem)"
          />
          <DeleteAction
              show-icon
              title="确认删除该仓库？"
              @confirm="removeRepository(record as GitRepositoryItem)"
          />
        </template>
      </template>
    </DataTable>

    <GitRepositoryFormModal
        v-model:open="modalOpen"
        :repository="editingRepository"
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
