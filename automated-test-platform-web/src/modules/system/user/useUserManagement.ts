/**
 * 用户管理请求编排
 * 职责：封装用户列表分页查询、角色选项、用户增删改与重置密码，供 UserManagementTab 使用
 *
 * @Author ByDWL
 */
import {NUMERIC_FLAG_FALSE, NUMERIC_FLAG_TRUE} from '@/constants/backend'
import type {UserCreatePayload, UserItem, UserUpdatePayload} from './types'

type StatusFilter = 'all' | EnableStatus

export function useUserManagement() {
    const filters = reactive<UserFilterState>({keyword: '', statusFilter: FILTER_ALL_VALUE})
    const {
        rows: users,
        loading,
        pagination,
        load: loadUsers,
        search: handleSearch,
        handleTableChange,
        resetPage,
    } = usePagedListQuery<UserItem>({
        clearOnError: true,
        request: (pageNum, pageSize) =>
            pageUsers({
                pageNum,
                pageSize,
                username: filters.keyword.trim() || undefined,
                status: filters.statusFilter === FILTER_ALL_VALUE ? undefined : filters.statusFilter,
            }),
    })
    // 保留原筛选引用，模板与既有测试可继续直接使用 keyword、statusFilter
    const keyword = computed({
        get: () => filters.keyword,
        set: (value: string) => {
            filters.keyword = value
        },
    })
    const statusFilter = computed({
        get: () => filters.statusFilter,
        set: (value: StatusFilter) => {
            filters.statusFilter = value
        },
    })

    async function resetFilter(): Promise<void> {
        filters.keyword = ''
        filters.statusFilter = FILTER_ALL_VALUE
        resetPage()
        await loadUsers()
    }

    // 角色选项（创建用户时使用）
    const roleOptions = ref<SelectOption<Id>[]>([])

    async function loadRoleOptions(): Promise<void> {
        try {
            const roles = await listRoles()
            roleOptions.value = roles.map((role) => ({label: role.roleName, value: role.id}))
        } catch {
            roleOptions.value = []
        }
    }

    // 新增 / 编辑用户
    const {
        open: formModalOpen,
        editing: editingUser,
        submitting,
        openCreate: openCreateModal,
        openEdit: openEditModal,
        runSubmit,
    } = useFormModal<UserItem>()

    async function submitUserForm(userForm: UserFormState): Promise<void> {
        await runSubmit(async () => {
            const editingId = editingUser.value?.id ?? null
            if (editingId === null) {
                const payload: UserCreatePayload = {
                    username: userForm.username.trim(),
                    password: userForm.password,
                    realName: userForm.realName.trim(),
                    email: userForm.email.trim(),
                    roleIds: userForm.roleIds,
                }
                await createUser(payload)
                message.success('用户创建成功')
            } else {
                const payload: UserUpdatePayload = {
                    realName: userForm.realName.trim(),
                    email: userForm.email.trim(),
                    status: userForm.status,
                }
                await updateUser(editingId, payload)
                message.success('用户信息已更新')
            }
        }, loadUsers)
    }

    async function toggleStatus(record: UserItem): Promise<void> {
        try {
            await updateUser(record.id, {
                realName: record.realName,
                email: record.email,
                status: record.status === NUMERIC_FLAG_TRUE ? NUMERIC_FLAG_FALSE : NUMERIC_FLAG_TRUE,
            })
            message.success(record.status === NUMERIC_FLAG_TRUE ? '用户已禁用' : '用户已启用')
            await loadUsers()
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    async function removeUser(record: UserItem): Promise<void> {
        try {
            await deleteUser(record.id)
            message.success('用户已删除')
            await loadUsers()
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    // 重置密码
    const passwordModalOpen = ref(false)
    const passwordTarget = ref<UserItem | null>(null)
    const resetting = ref(false)

    function openPasswordModal(record: UserItem): void {
        passwordTarget.value = record
        passwordModalOpen.value = true
    }

    async function submitResetPassword(newPassword: string): Promise<void> {
        const target = passwordTarget.value
        if (!target) {
            return
        }
        resetting.value = true
        try {
            await resetPassword(target.id, {newPassword})
            message.success(`已重置 ${target.username} 的密码`)
            passwordModalOpen.value = false
        } catch {
            // 统一错误提示由请求拦截器处理
        } finally {
            resetting.value = false
        }
    }

    function importUsers(): void {
        message.info('后端暂未提供用户批量导入接口，当前仅支持单个创建')
    }

    onMounted(() => {
        void loadUsers()
        void loadRoleOptions()
    })

    return {
        loading,
        users,
        pagination,
        filters,
        keyword,
        statusFilter,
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
    }
}
