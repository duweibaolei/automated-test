/**
 * 用例步骤编辑状态
 * 职责：步骤编辑弹窗、按差异保存步骤与顺序调整
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'

/**
 * 步骤模块依赖的跨模块状态与回调
 */
export interface CaseStepsDeps {
    // 当前选中用例 ID
    selectedCaseId: Ref<Id | null>
    // 当前选中用例详情
    selectedCase: Ref<TestCaseDetail | null>
    // 重新加载用例详情
    loadCaseDetail: (id: Id) => Promise<void>
}

export function useCaseSteps(deps: CaseStepsDeps) {
    // 步骤编辑弹窗
    const stepModalOpen = ref(false)
    const stepEditorSteps = ref<CaseStep[]>([])
    const stepSaving = ref(false)

    // 打开步骤编辑弹窗
    function openStepEditor(steps: CaseStep[]): void {
        stepEditorSteps.value = steps.map((step) => ({...step}))
        stepModalOpen.value = true
    }

    // 按差异新增、更新或删除步骤，并在需要时调整顺序
    async function saveSteps(edited: CaseStep[]): Promise<void> {
        const caseId = deps.selectedCaseId.value
        if (!caseId) {
            return
        }
        const plan = planStepChanges(deps.selectedCase.value?.steps ?? [], edited)
        const changed = plan.creates.length > 0 || plan.updates.length > 0 || plan.removals.length > 0
        if (!changed && !plan.needsReorder) {
            message.info('步骤没有变化')
            stepModalOpen.value = false
            return
        }

        stepSaving.value = true
        try {
            const createdIds = new Map<string, Id>()
            for (const create of plan.creates) {
                const newId = await createCaseStep(caseId, create.payload)
                createdIds.set(String(create.tempId), newId)
            }
            for (const update of plan.updates) {
                await updateCaseStep(caseId, update.stepId, update.payload)
            }
            for (const removal of plan.removals) {
                await deleteCaseStep(caseId, removal)
            }
            if (plan.needsReorder && plan.order.length > 0) {
                const orderedIds = plan.order.map((id) => createdIds.get(String(id)) ?? id)
                await reorderCaseSteps(caseId, orderedIds)
            }
            message.success('步骤已保存')
            stepModalOpen.value = false
            await deps.loadCaseDetail(caseId)
        } catch {
            // 失败提示由请求层统一弹出
        } finally {
            stepSaving.value = false
        }
    }

    return {
        stepModalOpen,
        stepEditorSteps,
        stepSaving,
        openStepEditor,
        saveSteps,
    }
}
