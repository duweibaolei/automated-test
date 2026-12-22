/**
 * 单步调试抽屉宿主状态
 * 职责：仅维护调试抽屉开关与来源执行记录；调试会话内部状态由 DebugSessionDrawer 自治
 *
 * @Author ByDWL
 */
import type {TaskExecution} from '../../shared/types'

export function useTaskDebug() {
    // 单步调试抽屉开关与来源执行记录
    const debugDrawerOpen = ref(false)
    const debugExecution = ref<TaskExecution | null>(null)

    // 从一条执行记录打开单步调试抽屉
    function openDebugDrawer(row: TaskExecution): void {
        debugExecution.value = row
        debugDrawerOpen.value = true
    }

    return {
        debugDrawerOpen,
        debugExecution,
        openDebugDrawer,
    }
}
