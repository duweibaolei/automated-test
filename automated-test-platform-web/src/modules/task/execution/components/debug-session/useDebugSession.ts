/**
 * 单步调试抽屉会话状态
 * 职责：创建调试会话、每 2 秒轮询详情、控制下一步/继续/停止动作，
 * 终态或抽屉关闭时清理定时器；关闭抽屉只停止轮询，不停止调试会话
 *
 * @Author ByDWL
 */
import type {Ref} from 'vue'
import {DEBUG_SESSION_STATUS} from '@/constants/status'
import type {Id} from '@/types/common'
import {createDebugSession, getDebugSession} from '../../debug-api'
import {debugActions, debugStatusMeta} from '../../debug'
import type {DebugSessionDetail} from '../../debug-types'

/** 调试抽屉外部响应式输入 */
export interface DebugSessionDeps {
    // 抽屉是否打开
    open: Ref<boolean>
    // 来源执行记录 ID
    executionId: Ref<Id | undefined>
    // 执行记录标题（用例编号 + 名称）
    executionLabel: Ref<string | undefined>
}

/** 单步调试会话状态与行为 */
export function useDebugSession(deps: DebugSessionDeps) {
    const {open, executionId, executionLabel} = deps

    // 轮询间隔统一维护在 constants/common，此处保留语义化别名
    const POLL_INTERVAL_MS = DEFAULT_POLL_INTERVAL_MS

    // 终态集合
    const TERMINAL_STATUSES = [
        DEBUG_SESSION_STATUS.COMPLETED,
        DEBUG_SESSION_STATUS.STOPPED,
        DEBUG_SESSION_STATUS.FAILED,
        DEBUG_SESSION_STATUS.EXPIRED,
    ] as const

    const sessionId = ref<Id>()
    const detail = ref<DebugSessionDetail | null>(null)
    const loading = ref(false)
    const actionLoading = ref(false)
    const errorMessage = ref('')
    let timer: ReturnType<typeof setInterval> | null = null

    const title = computed(() => `单步调试 — ${executionLabel.value || executionId.value || ''}`)
    const statusMeta = computed(() => debugStatusMeta(detail.value?.status))
    const actions = computed(() => debugActions(detail.value?.status))
    const isTerminal = computed(() =>
        TERMINAL_STATUSES.includes(detail.value?.status as (typeof TERMINAL_STATUSES)[number]),
    )
    const screenshotSrc = computed(() => {
        const shot = detail.value?.currentScreenshot
        return shot ? `data:image/png;base64,${shot}` : ''
    })
    const errorText = computed(() => {
        const current = detail.value
        if (!current) {
            return errorMessage.value
        }
        if (current.errorMessage) {
            return current.errorMessage
        }
        if (current.status === DEBUG_SESSION_STATUS.FAILED) {
            return '调试执行失败，请查看节点日志'
        }
        if (current.status === DEBUG_SESSION_STATUS.EXPIRED) {
            return '调试会话已超时或失联，请重新发起'
        }
        return errorMessage.value
    })

    // 停止轮询并清理定时器
    function stopPolling(): void {
        if (timer !== null) {
            clearInterval(timer)
            timer = null
        }
    }

    // 启动轮询
    function startPolling(): void {
        stopPolling()
        timer = setInterval(() => {
            void refresh()
        }, POLL_INTERVAL_MS)
    }

    // 刷新一次详情
    async function refresh(): Promise<void> {
        if (!sessionId.value) {
            return
        }
        try {
            detail.value = await getDebugSession(sessionId.value)
            if (isTerminal.value) {
                stopPolling()
            }
        } catch {
            errorMessage.value = '调试会话详情加载失败'
            stopPolling()
        }
    }

    // 打开抽屉时创建会话并开始轮询
    async function openSession(): Promise<void> {
        stopPolling()
        sessionId.value = undefined
        detail.value = null
        errorMessage.value = ''
        if (!executionId.value) {
            errorMessage.value = '缺少执行记录，无法发起调试'
            return
        }
        loading.value = true
        try {
            sessionId.value = await createDebugSession(executionId.value)
            await refresh()
            if (!isTerminal.value) {
                startPolling()
            }
        } catch {
            errorMessage.value = '调试会话创建失败'
        } finally {
            loading.value = false
        }
    }

    // 执行控制操作并立即刷新
    async function runAction(action: (id: Id) => Promise<void>): Promise<void> {
        if (!sessionId.value || actionLoading.value) {
            return
        }
        actionLoading.value = true
        try {
            await action(sessionId.value)
            await refresh()
        } catch {
            // 统一请求层已提示错误
        } finally {
            actionLoading.value = false
        }
    }

    watch(open, (isOpen) => {
        if (isOpen) {
            void openSession()
        } else {
            stopPolling()
        }
    })

    onUnmounted(stopPolling)

    return {
        detail,
        loading,
        actionLoading,
        title,
        statusMeta,
        actions,
        screenshotSrc,
        errorText,
        runAction,
    }
}
