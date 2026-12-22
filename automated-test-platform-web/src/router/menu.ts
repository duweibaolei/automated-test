/**
 * 侧边栏菜单配置
 * 菜单项由业务模块清单声明，经统一调度入口按分组顺序编排
 *
 * @Author ByDWL
 */
import {moduleDispatcher} from '@/dispatch'
import type {MenuGroup} from '@/types/module'

export const MENU_GROUPS: MenuGroup[] = moduleDispatcher.getMenuGroups()
