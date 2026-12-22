/**
 * 角色权限标签页状态
 * 职责：角色列表、权限树、权限勾选与角色增删改查编排
 *
 * @Author ByDWL
 */
import {useFormModal} from '@/composables/useFormModal'
import type {Id} from '@/types/common'
import {getPermissionTree} from '../api/permission'
import {createRole, deleteRole, getRole, listRoles, updateRole} from '../api/role'
import type {RoleFormState} from '../config'
import type {PermissionTreeNode} from '../permission-tree'
import {collectLeafPermissionIds, collectPermissionIds, toPermissionTreeNodes} from '../permission-tree'
import type {RoleItem} from '../types'

export function useRolePermission() {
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
                void selectRole(roles.value[0])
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

    return {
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
    }
}
