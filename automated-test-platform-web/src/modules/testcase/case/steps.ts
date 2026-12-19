/**
 * 用例步骤差异归类
 * 职责：把编辑后的步骤列表与原始列表对比，归类为新增/更新/删除，并判断是否需要重排
 * 说明：纯函数，不发起请求，便于单测覆盖
 *
 * @Author ByDWL
 */

// 新增步骤（临时 ID 与入参）
export interface StepCreatePlan {
    tempId: Id
    payload: CaseStepPayload
}

// 更新步骤（后端步骤 ID 与入参）
export interface StepUpdatePlan {
    stepId: Id
    payload: CaseStepPayload
}

// 步骤变更计划
export interface StepMutationPlan {
    creates: StepCreatePlan[]
    updates: StepUpdatePlan[]
    removals: Id[]
    // 编辑后的完整顺序，新增项暂用临时 ID 占位
    order: Id[]
    // 是否需要调用排序接口
    needsReorder: boolean
}

// 临时 ID 前缀
const TEMP_ID_PREFIX = 'new-'

// 判断是否为前端临时步骤 ID
export function isTempStepId(id: Id): boolean {
    return String(id).startsWith(TEMP_ID_PREFIX)
}

// 比较可空字段是否等价
function sameValue(left: unknown, right: unknown): boolean {
    const normalize = (value: unknown): string => (value === undefined || value === null ? '' : String(value))
    return normalize(left) === normalize(right)
}

// 把步骤转成接口入参
function toPayload(step: CaseStep): CaseStepPayload {
    return {
        elementId: step.elementId,
        actionType: step.actionType,
        actionValue: step.actionValue || undefined,
        assertType: step.assertType,
        assertValue: step.assertValue || undefined,
        waitTimeout: step.waitTimeout,
        description: step.description || undefined,
    }
}

// 判断两个步骤的字段是否一致（不含顺序）
function sameStepFields(left: CaseStep, right: CaseStep): boolean {
    return (
        sameValue(left.elementId, right.elementId) &&
        sameValue(left.actionType, right.actionType) &&
        sameValue(left.actionValue, right.actionValue) &&
        sameValue(left.assertType, right.assertType) &&
        sameValue(left.assertValue, right.assertValue) &&
        sameValue(left.waitTimeout, right.waitTimeout) &&
        sameValue(left.description, right.description)
    )
}

/**
 * 生成步骤变更计划
 *
 * @param original 后端返回的原始步骤
 * @param edited   编辑器中的步骤（含临时 ID）
 * @return 变更计划
 */
export function planStepChanges(original: CaseStep[], edited: CaseStep[]): StepMutationPlan {
    const originalMap = new Map(original.map((step) => [String(step.id), step]))
    const editedIds = new Set(edited.filter((step) => !isTempStepId(step.id)).map((step) => String(step.id)))

    const creates: StepCreatePlan[] = []
    const updates: StepUpdatePlan[] = []
    const removals: Id[] = []

    for (const step of edited) {
        if (isTempStepId(step.id)) {
            creates.push({tempId: step.id, payload: toPayload(step)})
            continue
        }
        const before = originalMap.get(String(step.id))
        if (before && !sameStepFields(before, step)) {
            updates.push({stepId: step.id, payload: toPayload(step)})
        }
    }
    for (const step of original) {
        if (!editedIds.has(String(step.id))) {
            removals.push(step.id)
        }
    }

    /* 仅当“已有步骤”的相对顺序变化，或有新步骤插到已有步骤之前时才需要重排；
     * 追加到末尾或删除后由服务端连续重排，均无需额外调用排序接口 */
    const editedPersistedOrder = edited.filter((step) => !isTempStepId(step.id)).map((step) => String(step.id))
    const editedPersistedSet = new Set(editedPersistedOrder)
    const commonOriginalOrder = original.map((step) => String(step.id)).filter((id) => editedPersistedSet.has(id))
    let needsReorder = commonOriginalOrder.join(',') !== editedPersistedOrder.join(',')

    if (!needsReorder) {
        const tempIndexes: number[] = []
        const persistedIndexes: number[] = []
        edited.forEach((step, index) => {
            if (isTempStepId(step.id)) {
                tempIndexes.push(index)
            } else {
                persistedIndexes.push(index)
            }
        })
        if (tempIndexes.length > 0 && persistedIndexes.length > 0) {
            needsReorder = Math.min(...tempIndexes) < Math.max(...persistedIndexes)
        }
    }

    return {
        creates,
        updates,
        removals,
        order: edited.map((step) => step.id),
        needsReorder,
    }
}
