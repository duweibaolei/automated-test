/**
 * 环境变量页面状态
 * 职责：封装分页查询、筛选、增删改与环境下拉选项
 * 说明：已对接真实后端动作 system.query、system.command（resource=envVariable）
 *
 * @Author ByDWL
 */
import type {EnvironmentItem} from '@/modules/system/environment/types'
import type {EnvironmentVariableItem} from './types'

export function useEnvVariables() {
    const environments = ref<EnvironmentItem[]>([])
    const filters = reactive<VariableFilterState>({keyword: '', envFilter: FILTER_ALL_VALUE})
    const {
        rows: variables,
        loading,
        pagination,
        load: loadVariables,
        search: handleSearch,
        handleTableChange,
        resetPage,
    } = usePagedListQuery<EnvironmentVariableItem>({
        clearOnError: true,
        request: (pageNum, pageSize) =>
            pageEnvVariables({
                pageNum,
                pageSize,
                envId:
                    filters.envFilter === FILTER_ALL_VALUE || filters.envFilter === ENV_FILTER_GLOBAL_VALUE
                        ? undefined
                        : filters.envFilter,
                globalOnly: filters.envFilter === ENV_FILTER_GLOBAL_VALUE ? true : undefined,
                varKey: filters.keyword.trim() || undefined,
            }),
    })
    const keyword = computed({
        get: () => filters.keyword,
        set: (value: string) => {
            filters.keyword = value
        },
    })
    const envFilter = computed({
        get: () => filters.envFilter,
        set: (value: Id | 'all') => {
            filters.envFilter = value
        },
    })

    const envOptions = computed(() => buildEnvVariableEnvOptions(environments.value))

    function envLabelOf(envId: Id | null): string {
        if (envId === null) {
            return '全局默认'
        }
        return environments.value.find((item) => item.id === envId)?.envName ?? String(envId)
    }

    async function loadEnvironments(): Promise<void> {
        try {
            const result = await pageEnvironments({pageNum: FIRST_PAGE_NUM, pageSize: FETCH_ALL_PAGE_SIZE})
            environments.value = result.data
        } catch {
            environments.value = []
        }
    }

    function handleEnvChange(): void {
        resetPage()
        void loadVariables()
    }

    // 新增 / 编辑变量
    const {
        open: modalOpen,
        editing: editingVariable,
        submitting,
        openCreate,
        openEdit,
        runSubmit,
    } = useFormModal<EnvironmentVariableItem>()
    const form = reactive<VariableFormState>(createVariableForm())

    const isEditing = computed(() => editingVariable.value !== null)

    function openCreateModal(): void {
        openCreate()
        Object.assign(form, createVariableForm())
    }

    function openEditModal(record: EnvironmentVariableItem): void {
        openEdit(record)
        Object.assign(form, createVariableForm(record))
    }

    async function submitForm(): Promise<void> {
        if (!form.variableKey.trim()) {
            message.warning('请填写变量名')
            return
        }
        if (!isEditing.value && !form.variableValue.trim()) {
            message.warning('请填写变量值')
            return
        }
        await runSubmit(async () => {
            if (editingVariable.value === null) {
                await createEnvVariable({
                    envId: form.envId === ENV_FILTER_GLOBAL_VALUE ? null : form.envId,
                    varKey: form.variableKey.trim(),
                    varValue: form.variableValue.trim(),
                    description: form.description.trim(),
                    isSecret: form.isSecret,
                })
                message.success('环境变量已创建')
            } else {
                await updateEnvVariable(editingVariable.value.id, {
                    varValue: form.variableValue.trim() || undefined,
                    description: form.description.trim(),
                    isSecret: form.isSecret,
                })
                message.success('环境变量已更新')
            }
        }, loadVariables)
    }

    async function removeVariable(record: EnvironmentVariableItem): Promise<void> {
        try {
            await deleteEnvVariable(record.id)
            message.success('环境变量已删除')
            await loadVariables()
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    async function resetFilter(): Promise<void> {
        filters.keyword = ''
        filters.envFilter = FILTER_ALL_VALUE
        resetPage()
        await loadVariables()
    }

    onMounted(() => {
        void loadEnvironments()
        void loadVariables()
    })

    return {
        loading,
        variables,
        pagination,
        filters,
        keyword,
        envFilter,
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
    }
}
