/**
 * 通用交互常量
 * 统一维护分页起始页、筛选“全部”值、特殊选项值与轮询间隔
 *
 * @Author ByDWL
 */

// 分页起始页码（后端页码从 1 开始）
export const FIRST_PAGE_NUM = 1

// 下拉筛选“全部”对应的选项值
export const FILTER_ALL_VALUE = 'all' as const

// 环境筛选“仅全局变量”对应的选项值
export const ENV_FILTER_GLOBAL_VALUE = '0' as const

// 日志增量拉取的初始序号
export const INITIAL_LOG_SEQ = 0

// 默认状态轮询间隔（毫秒，适用于执行日志、调试会话等场景）
export const DEFAULT_POLL_INTERVAL_MS = 2000
