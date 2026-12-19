/**
 * 用例绑定关系状态
 * 职责：当前用例与标签、链路、测试数据集的绑定/解绑/清空，以及跨用例批量绑定标签
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'

/**
 * 绑定模块依赖的跨模块状态与回调
 */
export interface CaseBindingsDeps {
    // 当前选中用例 ID
    selectedCaseId: Ref<Id | null>
    // 重新加载用例列表
    loadCases: () => Promise<void>
    // 选中指定用例并加载详情
    selectCase: (id: Id) => Promise<void>
    // 重新加载指定用例详情
    loadCaseDetail: (id: Id) => Promise<void>
}

export function useCaseBindings(deps: CaseBindingsDeps) {
    // 批量绑定标签弹窗
    const batchBindModalOpen = ref(false)

    // 绑定变更后刷新列表与当前详情
    async function refreshAfterBinding(caseId: Id): Promise<void> {
        await deps.loadCases()
        await deps.selectCase(caseId)
    }

    // 打开批量绑定标签弹窗
    function openBatchBind(): void {
        batchBindModalOpen.value = true
    }

    // 跨用例批量绑定标签
    async function submitBatchBind(payload: { caseIds: Id[]; tagIds: Id[] }): Promise<void> {
        if (payload.caseIds.length === 0 || payload.tagIds.length === 0) {
            message.warning('请选择用例与标签')
            return
        }
        try {
            const bound = await batchBindCaseTags(payload.caseIds, payload.tagIds)
            message.success(`已为 ${bound} 个用例绑定标签`)
            batchBindModalOpen.value = false
            await deps.loadCases()
            const current = deps.selectedCaseId.value
            if (current && payload.caseIds.includes(current)) {
                await deps.loadCaseDetail(current)
            }
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 为当前用例追加绑定标签
    async function bindTagsToSelected(tagIds: Id[]): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId || tagIds.length === 0) {
            return
        }
        try {
            await bindCaseTags(caseId, tagIds)
            message.success('标签绑定成功')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 解绑当前用例的单个标签
    async function unbindTagFromSelected(tagId: Id): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId) {
            return
        }
        try {
            await unbindCaseTag(caseId, tagId)
            message.success('标签已解绑')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 清空当前用例的全部标签
    async function clearSelectedTags(): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId) {
            return
        }
        try {
            await clearCaseTags(caseId)
            message.success('标签已清空')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 为当前用例追加绑定链路
    async function bindLinksToSelected(linkIds: Id[]): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId || linkIds.length === 0) {
            return
        }
        try {
            await bindCaseLinks(caseId, linkIds)
            message.success('链路绑定成功')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 解绑当前用例的单条链路
    async function unbindLinkFromSelected(linkId: Id): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId) {
            return
        }
        try {
            await unbindCaseLink(caseId, linkId)
            message.success('链路已解绑')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 清空当前用例的全部链路
    async function clearSelectedLinks(): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId) {
            return
        }
        try {
            await clearCaseLinks(caseId)
            message.success('链路已清空')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 为当前用例追加绑定测试数据集
    async function bindDataSetsToSelected(dataSetIds: Id[]): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId || dataSetIds.length === 0) {
            return
        }
        try {
            await bindCaseDataSets(caseId, dataSetIds)
            message.success('数据集绑定成功')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 解绑当前用例的单个测试数据集
    async function unbindDataSetFromSelected(dataSetId: Id): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId) {
            return
        }
        try {
            await unbindCaseDataSet(caseId, dataSetId)
            message.success('数据集已解绑')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    // 清空当前用例的测试数据集
    async function clearSelectedDataSets(): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId) {
            return
        }
        try {
            await clearCaseDataSets(caseId)
            message.success('数据集已清空')
            await refreshAfterBinding(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        }
    }

    return {
        batchBindModalOpen,
        openBatchBind,
        submitBatchBind,
        bindTagsToSelected,
        unbindTagFromSelected,
        clearSelectedTags,
        bindLinksToSelected,
        unbindLinkFromSelected,
        clearSelectedLinks,
        bindDataSetsToSelected,
        unbindDataSetFromSelected,
        clearSelectedDataSets,
    }
}
