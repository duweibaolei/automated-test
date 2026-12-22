/**
 * 侧边菜单分组常量
 * 分组键与展示顺序由调度器统一编排，业务模块只引用分组键
 *
 * @Author ByDWL
 */

// 菜单分组键
export const MENU_GROUP_KEYS = {
    OVERVIEW: 'overview',
    BUSINESS: 'business',
    AGENT: 'agent',
    SYSTEM: 'system',
} as const

// 菜单分组键类型
export type MenuGroupKey = (typeof MENU_GROUP_KEYS)[keyof typeof MENU_GROUP_KEYS]

// 菜单分组定义（按展示顺序排列）
export const MENU_GROUP_DEFINITIONS: ReadonlyArray<{ key: MenuGroupKey; label: string }> = [
    {key: MENU_GROUP_KEYS.OVERVIEW, label: '概览'},
    {key: MENU_GROUP_KEYS.BUSINESS, label: '业务模块'},
    {key: MENU_GROUP_KEYS.AGENT, label: 'Agent'},
    {key: MENU_GROUP_KEYS.SYSTEM, label: '系统'},
]
