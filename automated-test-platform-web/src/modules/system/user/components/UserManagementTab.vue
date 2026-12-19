<!--
  用户管理标签页

  已对接真实后端动作：system.query、system.command（resource=user、role）
  组件只负责模板渲染，请求编排与状态下沉到 useUserManagement。
  @Author ByDWL
-->
<script lang="ts" setup>
import {NUMERIC_FLAG_TRUE} from '@/constants/backend'

const cellRenderers = {
  roleNames: tagsCell<UserItem>(
      (record) =>
          (record.roleNames ?? []).map((role) => ({
            key: role,
            label: role,
            color: 'blue',
          })),
      '未分配',
  ),
  lastLoginTime: displayCell<UserItem>((record) => record.lastLoginTime, 'datetime', '从未登录'),
  status: statusCell<UserItem>((record) => enableStatusMeta(record.status)),
}

const {
  loading,
  users,
  pagination,
  filters,
  handleSearch,
  handleTableChange,
  resetFilter,
  roleOptions,
  formModalOpen,
  editingUser,
  submitting,
  openCreateModal,
  openEditModal,
  submitUserForm,
  toggleStatus,
  removeUser,
  passwordModalOpen,
  passwordTarget,
  resetting,
  openPasswordModal,
  submitResetPassword,
  importUsers,
} = useUserManagement()

// 状态下拉保持选中即查询；关键词只在搜索事件中查询
function handleFilterChange(name: keyof UserFilterState): void {
  if (name === 'statusFilter') {
    void handleSearch()
  }
}
</script>

<template>
  <div>
    <FilterBar
        :fields="USER_FILTER_FIELDS"
        :model="filters"
        :show-search="false"
        @change="handleFilterChange"
        @reset="resetFilter"
        @search="handleSearch"
    >
      <template #right>
        <ActionButton action="import" text="批量导入" @click="importUsers"/>
        <ActionButton action="create" text="新增用户" @click="openCreateModal"/>
      </template>
    </FilterBar>

    <a-alert
        class="api-alert"
        description="用户分页、详情、创建、更新、删除和重置密码使用 system.query、system.command，resource=user；角色下拉使用 resource=role 的 list 查询。"
        message="本面板已对接真实后端接口"
        show-icon
        type="success"
    />

    <DataTable
        :cell-renderers="cellRenderers"
        :columns="USER_TABLE_COLUMNS"
        :data-source="users"
        :loading="loading"
        :pagination="pagination"
        :scroll="{x: 1180}"
        empty-description="暂无用户数据（请确认后端已启动并完成初始化）"
        @change="handleTableChange"
    >
      <template #bodyCell="{column, record}">
        <template v-if="column.key === 'action'">
          <ActionButton action="edit" size="small" type="link" @click="openEditModal(record as UserItem)"/>
          <ActionButton
              action="default"
              size="small"
              text="重置密码"
              type="link"
              @click="openPasswordModal(record as UserItem)"
          >
            <template #icon>
              <KeyOutlined/>
            </template>
          </ActionButton>
          <ActionButton
              :action="record.status === NUMERIC_FLAG_TRUE ? 'disable' : 'enable'"
              :show-icon="false"
              :text="record.status === NUMERIC_FLAG_TRUE ? '禁用' : '启用'"
              size="small"
              type="link"
              @click="toggleStatus(record as UserItem)"
          />
          <DeleteAction show-icon title="确认删除该用户？" @confirm="removeUser(record as UserItem)"/>
        </template>
      </template>
    </DataTable>

    <UserFormModal
        v-model:open="formModalOpen"
        :role-options="roleOptions"
        :submitting="submitting"
        :user="editingUser"
        @submit="submitUserForm"
    />

    <ResetPasswordModal
        v-model:open="passwordModalOpen"
        :submitting="resetting"
        :username="passwordTarget?.username ?? ''"
        @submit="submitResetPassword"
    />
  </div>
</template>

<style scoped>
.api-alert {
  margin-bottom: 16px;
}
</style>
