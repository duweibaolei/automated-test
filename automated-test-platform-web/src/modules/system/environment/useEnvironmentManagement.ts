/**
 * 环境配置请求编排
 * 职责：封装环境分页查询、增删改与状态切换，供 EnvironmentTab 使用
 *
 * @Author ByDWL
 */
import {NUMERIC_FLAG_FALSE, NUMERIC_FLAG_TRUE} from '@/constants/backend'
import type {EnvironmentItem} from './types'

export function useEnvironmentManagement() {
    const filters = reactive<EnvironmentFilterState>({keyword: ''})
    const {
        rows: environments,
        loading,
        pagination,
        load: loadEnvironments,
        search: handleSearch,
        handleTableChange,
    } = usePagedListQuery<EnvironmentItem>({
        clearOnError: true,
        request: (pageNum, pageSize) =>
            pageEnvironments({
                pageNum,
                pageSize,
                envName: filters.keyword.trim() || undefined,
            }),
    })
    // 保留原 keyword 引用入口，内部与 Schema 筛选共用同一状态
    const keyword = computed({
        get: () => filters.keyword,
        set: (value: string) => {
            filters.keyword = value
        },
    })

    // 新增 / 编辑环境
    const {
        open: modalOpen,
        editing: editingEnvironment,
        submitting,
        openCreate: openCreateModal,
        openEdit: openEditModal,
        runSubmit,
    } = useFormModal<EnvironmentItem>()

    async function submitForm(form: EnvironmentFormState): Promise<void> {
        await runSubmit(async () => {
            if (editingEnvironment.value === null) {
                await createEnvironment({
                    envCode: form.envCode.trim(),
                    envName: form.envName.trim(),
                    baseUrl: form.baseUrl.trim(),
                    description: form.description,
                })
                message.success('环境已创建')
            } else {
                await updateEnvironment(editingEnvironment.value.id, {
                    envCode: form.envCode.trim(),
                    envName: form.envName.trim(),
                    baseUrl: form.baseUrl.trim(),
                    description: form.description,
                    status: form.status,
                })
                message.success('环境已更新')
            }
        }, loadEnvironments)
    }

    async function toggleStatus(record: EnvironmentItem): Promise<void> {
        try {
            await updateEnvironment(record.id, {
                envCode: record.envCode,
                envName: record.envName,
                baseUrl: record.baseUrl,
                description: record.description,
                status: record.status === NUMERIC_FLAG_TRUE ? NUMERIC_FLAG_FALSE : NUMERIC_FLAG_TRUE,
            })
            message.success(record.status === NUMERIC_FLAG_TRUE ? '环境已禁用' : '环境已启用')
            await loadEnvironments()
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    async function removeEnvironment(record: EnvironmentItem): Promise<void> {
        try {
            await deleteEnvironment(record.id)
            message.success('环境已删除')
            await loadEnvironments()
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    onMounted(() => {
        void loadEnvironments()
    })

    return {
        loading,
        environments,
        pagination,
        filters,
        keyword,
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
    }
}
