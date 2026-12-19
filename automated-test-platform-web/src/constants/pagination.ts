/**
 * 分页与批量拉取常量
 * 统一维护全项目的分页大小与单次拉取上限口径
 *
 * @Author ByDWL
 */

// 默认分页大小（普通列表及 usePagedList 未显式指定时使用）
export const DEFAULT_PAGE_SIZE = 10

// 紧凑分页大小（标签页、侧边面板等空间有限的列表）
export const COMPACT_PAGE_SIZE = 8

// 风险评估分页大小
export const RISK_PAGE_SIZE = 5

// 单条拉取分页大小（仅取最新一条记录的场景）
export const FETCH_SINGLE_PAGE_SIZE = 1

// 近期历史拉取分页大小（任务历史报告、报告缺陷列表等）
export const RECENT_HISTORY_PAGE_SIZE = 50

// 全量拉取分页大小（下拉选项等一次性取全的场景）
export const FETCH_ALL_PAGE_SIZE = 200

// 执行日志单次拉取条数上限
export const EXECUTION_LOG_LIMIT = 200
