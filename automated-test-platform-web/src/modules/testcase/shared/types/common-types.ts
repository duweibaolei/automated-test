/**
 * 测试管理域共享基础类型。
 *
 * @Author ByDWL
 */

/** 自动化状态 */
export type AutomationStatus = 'automated' | 'partial' | 'manual' | 'unknown'

/** 用例来源 */
export type CaseSource = 'auto' | 'manual' | 'hybrid' | 'imported'

/** 用例状态 */
export type CaseStatus = 'active' | 'unstable' | 'disabled' | 'draft'

/** 用例优先级 */
export type CasePriority = 'P0' | 'P1' | 'P2'
