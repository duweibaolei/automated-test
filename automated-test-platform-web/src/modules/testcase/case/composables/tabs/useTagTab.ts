/**
 * 用例标签页签状态
 * 职责：标签列表加载与新建/编辑/删除弹窗
 *
 * @Author ByDWL
 */
import {caseTagApi} from '../../../shared/api'
import type {TagFormState} from '../../../tag/config'

export function useTagTab() {
    // 标签数据与加载状态
    const caseTags = ref<CaseTag[]>([])
    const tagLoading = ref(false)

    // 标签弹窗与编辑中的记录，空表示新增
    const tagModalOpen = ref(false)
    const editingTag = ref<CaseTag | null>(null)

    // 查询用例标签
    async function loadTags(): Promise<void> {
        tagLoading.value = true
        try {
            caseTags.value = await caseTagApi.list()
        } catch {
            caseTags.value = []
        } finally {
            tagLoading.value = false
        }
    }

    // 打开新建标签弹窗
    function openCreateTag(): void {
        editingTag.value = null
        tagModalOpen.value = true
    }

    // 打开编辑标签弹窗
    function editTag(record: CaseTag): void {
        editingTag.value = record
        tagModalOpen.value = true
    }

    // 提交标签表单（新建或编辑）
    async function submitTag(form: TagFormState): Promise<void> {
        if (!form.tagName.trim()) {
            message.warning('请输入标签名称')
            return
        }
        const payload = {tagName: form.tagName.trim(), tagColor: form.tagColor}
        try {
            if (editingTag.value) {
                await caseTagApi.update(editingTag.value.id, payload)
                message.success(`已更新标签「${payload.tagName}」`)
            } else {
                await caseTagApi.create(payload)
                message.success('标签创建成功')
            }
            tagModalOpen.value = false
            await loadTags()
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 删除标签
    async function removeTag(record: CaseTag): Promise<void> {
        try {
            await caseTagApi.delete(record.id)
            message.success(`已删除标签「${record.tagName}」`)
            await loadTags()
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    return {
        caseTags,
        tagLoading,
        tagModalOpen,
        editingTag,
        loadTags,
        openCreateTag,
        editTag,
        submitTag,
        removeTag,
    }
}
