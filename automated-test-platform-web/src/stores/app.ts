/**
 * 应用级 UI 状态
 *
 * @Author ByDWL
 */
import {ROUTE_PATHS} from '@/constants/route'

export const useAppStore = defineStore('app', () => {
    const sidebarCollapsed = ref(localStorage.getItem(SIDEBAR_COLLAPSED_STORAGE_KEY) === STORAGE_FLAG_ON)

    // 侧边栏待处理角标（静态演示值，接口落地后由待办聚合接口提供）
    const menuBadges = ref<Record<string, number>>({
        [ROUTE_PATHS.ANALYSIS]: 3,
        [ROUTE_PATHS.TASKS]: 1,
    })

    function toggleSidebar(): void {
        sidebarCollapsed.value = !sidebarCollapsed.value
        localStorage.setItem(SIDEBAR_COLLAPSED_STORAGE_KEY, sidebarCollapsed.value ? STORAGE_FLAG_ON : STORAGE_FLAG_OFF)
    }

    return {sidebarCollapsed, menuBadges, toggleSidebar}
})
