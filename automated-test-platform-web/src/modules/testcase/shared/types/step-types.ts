/**
 * 测试用例步骤相关类型。
 *
 * @Author ByDWL
 */
import type {Id} from '@/types/common'

/** 动作类型 */
export type ActionType = 'click' | 'fill' | 'select' | 'waitFor' | 'hover' | 'scroll' | 'navigate' | 'assert'

/** 断言类型 */
export type AssertType = 'url_contains' | 'visible' | 'text_match' | 'value_contains' | 'attribute'

/** 用例步骤，对应 case_step 表 */
export interface CaseStep {
    id: Id
    caseId?: Id
    stepOrder: number
    elementId?: Id
    elementName?: string
    actionType: ActionType
    actionValue?: string
    assertType?: AssertType
    assertValue?: string
    waitTimeout?: number
    description?: string
}

/** 用例步骤增改入参，顺序由 steps 接口或排序接口决定 */
export interface CaseStepPayload {
    elementId?: Id
    actionType: string
    actionValue?: string
    assertType?: string
    assertValue?: string
    waitTimeout?: number
    description?: string
}

/** 合并后的用例步骤入参，顺序由数组顺序决定 */
export interface MergeCaseStepPayload {
    elementId?: Id
    actionType: string
    actionValue?: string
    assertType?: string
    assertValue?: string
    waitTimeout?: number
}
