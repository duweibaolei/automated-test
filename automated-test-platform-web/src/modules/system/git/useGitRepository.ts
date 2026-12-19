/**
 * Git 仓库请求编排
 * 职责：封装仓库分页查询、增删改与状态切换，供 GitRepositoryTab 使用
 *
 * @Author ByDWL
 */
import {NUMERIC_FLAG_FALSE, NUMERIC_FLAG_TRUE} from '@/constants/backend'
import type {GitRepositoryItem, GitRepositoryPayload} from './types'

export function useGitRepository() {
    const filters = reactive<GitRepositoryFilterState>({keyword: ''})
    const {
        rows: repositories,
        loading,
        pagination,
        load: loadRepositories,
        search: handleSearch,
        handleTableChange,
    } = usePagedListQuery<GitRepositoryItem>({
        clearOnError: true,
        request: (pageNum, pageSize) =>
            pageGitRepositories({
                pageNum,
                pageSize,
                repoName: filters.keyword.trim() || undefined,
            }),
    })
    const keyword = computed({
        get: () => filters.keyword,
        set: (value: string) => {
            filters.keyword = value
        },
    })

    // 新增 / 编辑仓库
    const {
        open: modalOpen,
        editing: editingRepository,
        submitting,
        openCreate: openCreateModal,
        openEdit: openEditModal,
        runSubmit,
    } = useFormModal<GitRepositoryItem>()

    function buildPayload(form: GitRepositoryFormState): GitRepositoryPayload {
        const payload: GitRepositoryPayload = {
            repoName: form.repoName.trim(),
            repoUrl: form.repoUrl.trim(),
            branchDefault: form.branchDefault.trim(),
            credentialType: form.credentialType,
            webhookUrl: form.webhookUrl.trim() || undefined,
            status: form.status,
        }
        if (form.credentialKey.trim()) {
            payload.credentialKey = form.credentialKey.trim()
        }
        if (form.webhookSecret.trim()) {
            payload.webhookSecret = form.webhookSecret.trim()
        }
        return payload
    }

    async function submitForm(form: GitRepositoryFormState): Promise<void> {
        await runSubmit(async () => {
            const payload = buildPayload(form)
            if (editingRepository.value === null) {
                // 新增表单不展示状态，初始状态由后端聚合根决定，避免提交创建命令不支持的父类字段
                await createGitRepository({...payload, status: undefined})
                message.success('Git 仓库已创建')
            } else {
                await updateGitRepository(editingRepository.value.id, payload)
                message.success('Git 仓库已更新')
            }
        }, loadRepositories)
    }

    async function toggleStatus(record: GitRepositoryItem): Promise<void> {
        try {
            await updateGitRepository(record.id, {
                repoName: record.repoName,
                repoUrl: record.repoUrl,
                branchDefault: record.branchDefault,
                credentialType: record.credentialType,
                webhookUrl: record.webhookUrl,
                status: record.status === NUMERIC_FLAG_TRUE ? NUMERIC_FLAG_FALSE : NUMERIC_FLAG_TRUE,
            })
            message.success(record.status === NUMERIC_FLAG_TRUE ? '仓库已禁用' : '仓库已启用')
            await loadRepositories()
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    async function removeRepository(record: GitRepositoryItem): Promise<void> {
        try {
            await deleteGitRepository(record.id)
            message.success('仓库已删除')
            await loadRepositories()
        } catch {
            // 统一错误提示由请求拦截器处理
        }
    }

    onMounted(() => {
        void loadRepositories()
    })

    return {
        loading,
        repositories,
        pagination,
        filters,
        keyword,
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
    }
}
