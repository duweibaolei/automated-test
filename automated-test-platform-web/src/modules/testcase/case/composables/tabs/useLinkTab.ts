/**
 * 业务链路页签状态
 * 职责：业务链路列表加载、新建/编辑/删除弹窗与依赖图重建
 *
 * @Author ByDWL
 */
import {businessLinkApi} from '../../../shared/api'
import type {LinkFormState} from '../../../link/config'

export function useLinkTab() {
    // 业务链路数据与加载状态
    const businessLinks = ref<BusinessLink[]>([])
    const linkLoading = ref(false)

    // 业务链路弹窗与编辑中的记录，空表示新增
    const linkModalOpen = ref(false)
    const editingLink = ref<BusinessLink | null>(null)

    // 重建业务链路节点
    const rebuildingLinks = ref(false)

    // 查询业务链路
    async function loadLinks(): Promise<void> {
        linkLoading.value = true
        try {
            businessLinks.value = await businessLinkApi.list()
        } catch {
            businessLinks.value = []
        } finally {
            linkLoading.value = false
        }
    }

    // 打开新建业务链路弹窗
    function openCreateLink(): void {
        editingLink.value = null
        linkModalOpen.value = true
    }

    // 打开编辑业务链路弹窗
    function editLink(record: BusinessLink): void {
        editingLink.value = record
        linkModalOpen.value = true
    }

    // 提交业务链路表单（新建或编辑）
    async function submitLink(form: LinkFormState): Promise<void> {
        if (!form.linkName.trim()) {
            message.warning('请输入链路名称')
            return
        }
        const payload = {
            linkName: form.linkName.trim(),
            description: form.description,
            source: form.source,
        }
        try {
            if (editingLink.value) {
                await businessLinkApi.update(editingLink.value.id, {...payload, status: form.status})
                message.success(`已更新业务链路 ${editingLink.value.linkNo}`)
            } else {
                await businessLinkApi.create(payload)
                message.success('业务链路创建成功')
            }
            linkModalOpen.value = false
            await loadLinks()
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 删除业务链路
    async function removeLink(record: BusinessLink): Promise<void> {
        try {
            await businessLinkApi.delete(record.id)
            message.success(`已删除业务链路 ${record.linkNo}`)
            await loadLinks()
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 重建业务链路节点
    async function rebuildLink(payload: { linkId: BusinessLink['id']; analysisId: Id }): Promise<void> {
        rebuildingLinks.value = true
        try {
            const count = await rebuildBusinessLink(payload.linkId, payload.analysisId)
            message.success(`依赖图已重建，同步 ${count} 个节点`)
            await loadLinks()
        } catch {
            // 失败提示由请求层统一弹出
        } finally {
            rebuildingLinks.value = false
        }
    }

    return {
        businessLinks,
        linkLoading,
        rebuildingLinks,
        linkModalOpen,
        editingLink,
        loadLinks,
        openCreateLink,
        editLink,
        submitLink,
        removeLink,
        rebuildLink,
    }
}
