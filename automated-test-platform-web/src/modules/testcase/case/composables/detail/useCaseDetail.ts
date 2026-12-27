/**
 * 用例详情与版本历史状态
 * 职责：当前选中用例、详情请求竞态保护、版本历史抽屉与版本回滚
 *
 * @Author ByDWL
 */
import type {TestCaseTabKey} from '../../types'

/**
 * 详情模块依赖的跨模块回调
 */
export interface CaseDetailDeps {
    // 按页签懒加载候选数据
    ensureTabLoaded: (key: TestCaseTabKey) => Promise<void>
}

export function useCaseDetail(deps: CaseDetailDeps) {
    // 当前选中用例
    const selectedCaseId = ref<Id | null>(null)
    const selectedCase = ref<TestCaseDetail | null>(null)

    // 详情请求序号，仅最新选中项可写入详情
    let caseDetailRequestId = 0

    // 版本抽屉
    const versionDrawerOpen = ref(false)
    const caseVersions = ref<CaseVersion[]>([])
    const versionLoading = ref(false)

    // 查询用例详情，只有最新选中项的响应可以写入
    async function loadCaseDetail(id: Id): Promise<void> {
        const requestId = ++caseDetailRequestId
        try {
            const detail = await getTestCase(id)
            // 快速切换用例时丢弃迟到的旧详情，避免详情与列表高亮错位
            if (requestId === caseDetailRequestId) {
                selectedCase.value = detail
            }
        } catch {
            if (requestId === caseDetailRequestId) {
                selectedCase.value = null
            }
        }
    }

    // 选中用例
    async function selectCase(id: Id): Promise<void> {
        selectedCaseId.value = id
        // 详情内的标签、链路、数据集、步骤元素候选均需完整数据，按需触发懒加载
        void deps.ensureTabLoaded('tags')
        void deps.ensureTabLoaded('links')
        void deps.ensureTabLoaded('datasets')
        void deps.ensureTabLoaded('elements')
        await loadCaseDetail(id)
    }

    // 清空当前选中用例
    function clearSelection(): void {
        selectedCaseId.value = null
        selectedCase.value = null
    }

    // 拉取用例版本列表
    async function loadVersions(caseId: Id): Promise<void> {
        versionLoading.value = true
        try {
            caseVersions.value = await listCaseVersions(caseId)
        } catch {
            caseVersions.value = []
        } finally {
            versionLoading.value = false
        }
    }

    // 打开版本历史抽屉并拉取版本列表
    async function openVersions(caseId: Id): Promise<void> {
        versionDrawerOpen.value = true
        await loadVersions(caseId)
    }

    // 回滚到指定历史版本，回滚后刷新详情与版本列表
    async function rollbackVersion(version: CaseVersion): Promise<void> {
        const caseId = selectedCaseId.value
        if (!caseId) {
            return
        }
        await rollbackCaseVersion(caseId, version.version, selectedCase.value?.version)
        message.success(`已回滚到 v${version.version}`)
        await Promise.all([loadCaseDetail(caseId), loadVersions(caseId)])
    }

    return {
        selectedCaseId,
        selectedCase,
        loadCaseDetail,
        selectCase,
        clearSelection,
        versionDrawerOpen,
        caseVersions,
        versionLoading,
        openVersions,
        rollbackVersion,
    }
}
