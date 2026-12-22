<!--
  角色权限标签页

  已对接真实后端动作：system.query/command（resource=role、permission）
  本组件负责列表、权限保存与提示，角色表单下沉到弹窗组件。
  @Author ByDWL
-->
<script lang="ts" setup>
import {countPermissionNodes} from '../permission-tree'
import {useRolePermission} from '../composables/useRolePermission'

const {
  loadingRoles,
  roles,
  selectedRoleId,
  selectedRoleName,
  loadingTree,
  loadingDetail,
  permissionTree,
  checkedKeys,
  halfCheckedKeys,
  saving,
  loadRoles,
  loadPermissionTree,
  selectRole,
  handleCheck,
  savePermissions,
  roleModalOpen,
  editingRole,
  submitting,
  openCreateRole,
  openEditRole,
  submitRoleForm,
  removeRole,
} = useRolePermission()

onMounted(() => {
  void loadRoles()
  void loadPermissionTree()
})
</script>

<template>
  <div>

    <a-row :gutter="16">
      <a-col :lg="9" :xs="24">
        <SectionCard class="role-panel">
          <template #title>角色列表</template>
          <template #extra>
            <ActionButton action="create" size="small" text="新增角色" @click="openCreateRole"/>
          </template>

          <a-spin :spinning="loadingRoles">
            <div class="role-list">
              <div
                  v-for="role in roles"
                  :key="role.id"
                  :class="{'role-item--active': selectedRoleId === role.id}"
                  class="role-item"
                  @click="selectRole(role)"
              >
                <div class="role-item__head">
                  <span class="role-name">{{ role.roleName }}</span>
                  <StatusTag :meta="enableStatusMeta(role.status)"/>
                </div>
                <div class="role-code mono">{{ role.roleCode }}</div>
                <div class="role-desc">
                  <DisplayValue :value="role.description" empty-text="暂无描述"/>
                </div>
                <div class="role-item__footer">
                  <span class="text-muted">权限 {{ countPermissionNodes(role.permissions) }} 项</span>
                  <div class="role-actions" @click.stop>
                    <ActionButton
                        action="edit"
                        size="small"
                        type="link"
                        @click="openEditRole(role)"
                    />
                    <DeleteAction show-icon title="确认删除该角色？" @confirm="removeRole(role)"/>
                  </div>
                </div>
              </div>
              <a-empty v-if="!loadingRoles && roles.length === 0" description="暂无角色数据"/>
            </div>
          </a-spin>
        </SectionCard>
      </a-col>

      <a-col :lg="15" :xs="24">
        <SectionCard class="permission-panel">
          <template #title>
            <span>权限配置</span>
            <a-tag class="title-tag" color="blue">{{ selectedRoleName }}</a-tag>
          </template>
          <template #extra>
            <ActionButton
                :loading="loadingTree"
                action="refresh"
                size="small"
                text="刷新权限树"
                @click="loadPermissionTree"
            />
            <ActionButton
                :disabled="!selectedRoleId"
                :loading="saving"
                action="default"
                size="small"
                text="保存权限"
                type="primary"
                @click="savePermissions"
            >
              <template #icon>
                <SafetyCertificateOutlined/>
              </template>
            </ActionButton>
          </template>

          <a-spin :spinning="loadingTree || loadingDetail">
            <div class="perm-summary">
                            <span
                            >已选 <strong>{{ checkedKeys.length }}</strong> 项</span
                            >
              <span class="text-muted"
              >半选 {{ halfCheckedKeys.length }} 项（保存时会一并提交父级菜单）</span
              >
            </div>
            <a-tree
                v-if="permissionTree.length > 0"
                :checked-keys="checkedKeys"
                :selectable="false"
                :tree-data="permissionTree"
                checkable
                default-expand-all
                @check="handleCheck"
            />
            <a-empty v-else description="暂无权限数据（请确认后端已启动并完成初始化）"/>
          </a-spin>
        </SectionCard>
      </a-col>
    </a-row>

    <RoleFormModal
        v-model:open="roleModalOpen"
        :role="editingRole"
        :submitting="submitting"
        @submit="submitRoleForm"
    />
  </div>
</template>

<style scoped>
.role-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: 520px;
  overflow-y: auto;
}

.role-item {
  padding: 10px 12px;
  border: 1px solid #eef0f4;
  border-radius: 8px;
  cursor: pointer;
  transition: border-color 0.2s,
  box-shadow 0.2s;
}

.role-item:hover {
  border-color: #bfdbfe;
}

.role-item--active {
  border-color: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.12);
}

.role-item__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.role-name {
  font-weight: 600;
  color: #0f172a;
}

.role-code {
  margin-top: 2px;
  font-size: 12px;
  color: #64748b;
}

.role-desc {
  margin-top: 4px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.5);
}

.role-item__footer {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 6px;
  font-size: 12px;
}

.role-actions {
  display: flex;
  gap: 2px;
}

.title-tag {
  margin-inline-start: 8px;
}

.perm-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
  font-size: 12px;
}

.permission-panel :deep(.ant-tree) {
  max-height: 480px;
  overflow-y: auto;
}
</style>
