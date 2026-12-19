<!--
  角色权限标签页

  已对接真实后端动作：system.query/command（resource=role、permission）
  本组件负责列表、权限保存与提示，角色表单下沉到弹窗组件。
  @Author ByDWL
-->
<script lang="ts" setup>
const loadingRoles = ref(false)
const roles = ref<RoleItem[]>([])
const selectedRoleId = ref<Id | null>(null)
const roleDetail = ref<RoleItem | null>(null)
const loadingDetail = ref(false)

const permissionTree = ref<PermissionTreeNode[]>([])
const loadingTree = ref(false)
const checkedKeys = ref<Id[]>([])
const halfCheckedKeys = ref<Id[]>([])
const saving = ref(false)

const selectedRoleName = computed(
    () => roles.value.find((role) => role.id === selectedRoleId.value)?.roleName ?? '未选择角色',
)

async function loadRoles(): Promise<void> {
  loadingRoles.value = true
  try {
    roles.value = await listRoles()
    if (selectedRoleId.value === null && roles.value.length > 0) {
      selectRole(roles.value[0])
    }
  } catch {
    roles.value = []
  } finally {
    loadingRoles.value = false
  }
}

async function loadPermissionTree(): Promise<void> {
  loadingTree.value = true
  try {
    const tree = await getPermissionTree()
    permissionTree.value = toPermissionTreeNodes(tree)
  } catch {
    permissionTree.value = []
  } finally {
    loadingTree.value = false
  }
}

async function selectRole(role: RoleItem): Promise<void> {
  selectedRoleId.value = role.id
  loadingDetail.value = true
  try {
    const detail = await getRole(role.id)
    roleDetail.value = detail
    checkedKeys.value = collectLeafPermissionIds(detail.permissions)
    halfCheckedKeys.value = []
  } catch {
    roleDetail.value = role
    checkedKeys.value = collectLeafPermissionIds(role.permissions)
    halfCheckedKeys.value = []
  } finally {
    loadingDetail.value = false
  }
}

function handleCheck(
    checked: (string | number)[] | { checked: (string | number)[]; halfChecked: (string | number)[] },
    info: { halfCheckedKeys?: (string | number)[] },
): void {
  if (Array.isArray(checked)) {
    checkedKeys.value = checked.map(String)
    halfCheckedKeys.value = (info.halfCheckedKeys ?? []).map(String)
  } else {
    checkedKeys.value = checked.checked.map(String)
    halfCheckedKeys.value = checked.halfChecked.map(String)
  }
}

async function savePermissions(): Promise<void> {
  const detail = roleDetail.value
  if (!detail) {
    message.warning('请先选择角色')
    return
  }
  saving.value = true
  try {
    await updateRole(detail.id, {
      roleName: detail.roleName,
      description: detail.description,
      status: detail.status,
      permissionIds: [...new Set([...checkedKeys.value, ...halfCheckedKeys.value])],
    })
    message.success('角色权限已保存')
    await loadRoles()
  } catch {
    // 统一错误提示由请求拦截器处理
  } finally {
    saving.value = false
  }
}

// 新增 / 编辑角色
const {
  open: roleModalOpen,
  editing: editingRole,
  submitting,
  openCreate: openCreateRole,
  openEdit: openEditRole,
  runSubmit,
} = useFormModal<RoleItem>()

async function submitRoleForm(roleForm: RoleFormState): Promise<void> {
  await runSubmit(async () => {
    if (editingRole.value === null) {
      await createRole({
        roleCode: roleForm.roleCode.trim(),
        roleName: roleForm.roleName.trim(),
        description: roleForm.description,
        permissionIds: [],
      })
      message.success('角色已创建，可在右侧配置权限')
    } else {
      const current = roleDetail.value?.id === editingRole.value.id ? roleDetail.value : editingRole.value
      await updateRole(editingRole.value.id, {
        roleName: roleForm.roleName.trim(),
        description: roleForm.description,
        status: roleForm.status,
        permissionIds: collectPermissionIds(current?.permissions),
      })
      message.success('角色信息已更新')
    }
  }, loadRoles)
}

async function removeRole(role: RoleItem): Promise<void> {
  try {
    await deleteRole(role.id)
    message.success('角色已删除')
    if (selectedRoleId.value === role.id) {
      selectedRoleId.value = null
      roleDetail.value = null
      checkedKeys.value = []
      halfCheckedKeys.value = []
    }
    await loadRoles()
  } catch {
    // 统一错误提示由请求拦截器处理
  }
}

onMounted(() => {
  void loadRoles()
  void loadPermissionTree()
})
</script>

<template>
  <div>
    <a-alert
        class="api-alert"
        description="角色与权限树统一使用 system.query、system.command，resource 分别为 role、permission。权限保存通过 UpdateRoleCommand.permissionIds 整体覆盖。"
        message="本面板已对接真实后端接口"
        show-icon
        type="success"
    />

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
.api-alert {
  margin-bottom: 16px;
}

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
