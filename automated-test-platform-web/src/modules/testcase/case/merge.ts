/**
 * AI 建议合并辅助：冲突判定、AI 步骤映射与合并请求拼装
 *
 * @Author ByDWL
 */

import {ACTION_TYPE, ASSERT_TYPE} from '@/constants/testcase'

// 前端可识别的动作类型，与后端 ActionType 保持一致
const KNOWN_ACTIONS = new Set<string>([
    ACTION_TYPE.CLICK,
    ACTION_TYPE.FILL,
    ACTION_TYPE.SELECT,
    ACTION_TYPE.WAIT_FOR,
    ACTION_TYPE.HOVER,
    ACTION_TYPE.SCROLL,
    ACTION_TYPE.NAVIGATE,
    ACTION_TYPE.ASSERT,
])

// 冲突类型展示文案
export const CONFLICT_LABELS: Record<string, string> = {
    SUGGEST_UPDATE: '建议更新',
    DUPLICATE_AUTO: '自动用例重复',
}

/**
 * 判断草稿是否可进入合并流程
 *
 * 仅人工参与维护的同名用例返回 true; 纯自动重复与无冲突返回 false
 *
 * @param draft AI 草稿
 * @return 是否可合并
 */
export function canMerge(draft: GeneratedCaseDraft): boolean {
    return draft.conflictType === 'SUGGEST_UPDATE' && Boolean(draft.existingCaseId)
}

/**
 * 把 AI 草稿步骤映射为用例步骤入参
 *
 * 映射规则与后端落库保持一致：navigate 保留动作并优先取 target；已知动作取 value 或
 * target；其他动作降级为 assert + text_match；断言统一追加为 assert + text_match
 *
 * @param draft AI 草稿
 * @return 步骤入参列表
 */
export function toAiStepPayloads(draft: GeneratedCaseDraft): MergeCaseStepPayload[] {
    const payloads: MergeCaseStepPayload[] = []
    for (const step of draft.steps ?? []) {
        const action = (step.action ?? '').trim()
        if (action.toLowerCase() === ACTION_TYPE.NAVIGATE) {
            payloads.push({actionType: ACTION_TYPE.NAVIGATE, actionValue: step.target || step.value || undefined})
            continue
        }
        if (KNOWN_ACTIONS.has(action)) {
            payloads.push({actionType: action, actionValue: step.value || step.target || undefined})
            continue
        }
        payloads.push({
            actionType: ACTION_TYPE.ASSERT,
            assertType: ASSERT_TYPE.TEXT_MATCH,
            assertValue: step.value || step.target || undefined,
        })
    }
    for (const assertion of draft.assertions ?? []) {
        if (!assertion?.trim()) {
            continue
        }
        payloads.push({actionType: ACTION_TYPE.ASSERT, assertType: ASSERT_TYPE.TEXT_MATCH, assertValue: assertion})
    }
    return payloads
}

/**
 * 把已有用例步骤转换为合并入参
 *
 * @param steps 已有步骤
 * @return 步骤入参列表
 */
export function toExistingStepPayloads(steps: CaseStep[]): MergeCaseStepPayload[] {
    return steps.map((step) => ({
        elementId: step.elementId,
        actionType: step.actionType,
        actionValue: step.actionValue,
        assertType: step.assertType,
        assertValue: step.assertValue,
        waitTimeout: step.waitTimeout,
    }))
}

// 合并基础信息，取用户在弹窗中确认的值
export interface MergeBaseInfo {
    caseName: string
    priority: CasePriority
    description?: string
    preCondition?: string
}

/**
 * 拼装合并请求
 *
 * @param expectedVersion 合并前读取的用例版本
 * @param base            用户确认的基础信息
 * @param keptSteps       保留的已有步骤
 * @param adoptedSteps    采用的 AI 步骤
 * @return 合并入参
 */
export function buildMergePayload(
    expectedVersion: number | undefined,
    base: MergeBaseInfo,
    keptSteps: CaseStep[],
    adoptedSteps: MergeCaseStepPayload[],
): MergeGeneratedCasePayload {
    return {
        expectedVersion,
        caseName: base.caseName.trim(),
        priority: base.priority,
        description: base.description ?? '',
        preCondition: base.preCondition ?? '',
        steps: [...toExistingStepPayloads(keptSteps), ...adoptedSteps],
    }
}
