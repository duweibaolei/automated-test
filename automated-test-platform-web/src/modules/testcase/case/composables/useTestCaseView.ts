/**
 * 测试用例页面状态
 * 职责：组合列表、详情、步骤、绑定与资源页签子模块，并统一按页签懒加载数据
 * 说明：五个页签均已对接统一动作接口，其余页签按需懒加载
 *
 * @Author ByDWL
 */
import type {TestCaseTabKey} from '../types'
import {useCaseList} from './list/useCaseList'
import {useCaseDetail} from './detail/useCaseDetail'
import {useCaseSteps} from './steps/useCaseSteps'
import {useCaseBindings} from './bindings/useCaseBindings'
import {useLinkTab} from './tabs/useLinkTab'
import {useElementTab} from './tabs/useElementTab'
import {useTagTab} from './tabs/useTagTab'
import {useDatasetTab} from './tabs/useDatasetTab'

export function useTestCaseView() {
    const linkTab = useLinkTab()
    const elementTab = useElementTab()
    const tagTab = useTagTab()
    const datasetTab = useDatasetTab()

    // 各页签是否已加载，用于懒加载
    const tabLoaded = ref<Record<TestCaseTabKey, boolean>>({
        cases: false,
        links: false,
        elements: false,
        tags: false,
        datasets: false,
    })

    const detail = useCaseDetail({ensureTabLoaded})
    const list = useCaseList({
        selectedCaseId: detail.selectedCaseId,
        selectCase: detail.selectCase,
        clearSelection: detail.clearSelection,
    })
    const steps = useCaseSteps({
        selectedCaseId: detail.selectedCaseId,
        selectedCase: detail.selectedCase,
        loadCaseDetail: detail.loadCaseDetail,
    })
    const bindings = useCaseBindings({
        selectedCaseId: detail.selectedCaseId,
        loadCases: list.loadCases,
        selectCase: detail.selectCase,
        loadCaseDetail: detail.loadCaseDetail,
    })

    // 按页签懒加载数据
    async function ensureTabLoaded(key: TestCaseTabKey): Promise<void> {
        if (tabLoaded.value[key]) {
            return
        }
        tabLoaded.value[key] = true
        switch (key) {
            case 'cases':
                await list.loadCases()
                break
            case 'links':
                await linkTab.loadLinks()
                break
            case 'elements':
                await elementTab.loadElements()
                break
            case 'tags':
                await tagTab.loadTags()
                break
            case 'datasets':
                await datasetTab.loadDataSets()
                break
        }
    }

    onMounted(() => {
        void ensureTabLoaded('cases')
    })

    return {
        ...list,
        ...detail,
        ...steps,
        ...bindings,
        ...linkTab,
        ...elementTab,
        ...tagTab,
        ...datasetTab,
        ensureTabLoaded,
    }
}
