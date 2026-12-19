/**
 * 登录态 Store
 *
 * @Author ByDWL
 */
export const useAuthStore = defineStore('auth', () => {
    const token = ref<string | null>(getAccessToken())
    const currentUser = ref<CurrentUser | null>(getCurrentUser())
    const permissions = ref<string[]>([])
    const permissionsLoaded = ref(false)

    // 权限码加载中的共享请求，避免并发导航重复调用
    let permissionsRequest: Promise<boolean> | null = null

    // 权限代际，登录态切换时递增，旧代际的响应不再写回
    let permissionsEpoch = 0

    const isAuthenticated = computed(() => Boolean(token.value))
    const displayName = computed(() => currentUser.value?.nickname || currentUser.value?.username || '未登录')

    function applyLogin(result: LoginResult): void {
        token.value = result.token
        setAccessToken(result.token)
        const user: CurrentUser = {
            userId: result.userId,
            username: result.username,
            nickname: result.nickname || result.username,
        }
        currentUser.value = user
        setCurrentUser(user)
        clearPermissions()
    }

    // 清空权限并失效在途请求，登出与换人登录时调用
    function clearPermissions(): void {
        permissionsEpoch += 1
        permissionsRequest = null
        permissions.value = []
        permissionsLoaded.value = false
    }

    // 加载当前用户权限码，成功才标记已加载；失败保留未加载状态，供下次导航重试
    async function loadPermissions(): Promise<boolean> {
        if (permissionsLoaded.value) {
            return true
        }
        if (!permissionsRequest) {
            const epoch = permissionsEpoch
            const request = getMyPermissions()
                .then((codes) => {
                    // 登录态已切换时丢弃旧代际响应，避免写回上一用户的权限
                    if (epoch !== permissionsEpoch) {
                        return false
                    }
                    permissions.value = codes
                    permissionsLoaded.value = true
                    return true
                })
                .catch(() => false)
                .finally(() => {
                    if (permissionsRequest === request) {
                        permissionsRequest = null
                    }
                })
            permissionsRequest = request
        }
        return permissionsRequest
    }

    // 判断是否拥有权限码；未加载时放行，最终仍由后端鉴权
    function hasPermission(code?: string): boolean {
        if (!code || !permissionsLoaded.value) {
            return true
        }
        return permissions.value.includes(code)
    }

    async function login(payload: LoginPayload): Promise<LoginResult> {
        const result = await loginApi(payload)
        applyLogin(result)
        return result
    }

    function reset(): void {
        token.value = null
        currentUser.value = null
        clearPermissions()
        clearAuth()
    }

    // 会话失效时同步清空登录态与本地存储，路由跳转由应用入口统一处理
    onSessionExpired(() => {
        reset()
    })

    async function logout(): Promise<void> {
        try {
            await logoutApi()
        } finally {
            reset()
        }
    }

    return {
        token,
        currentUser,
        permissions,
        permissionsLoaded,
        isAuthenticated,
        displayName,
        loadPermissions,
        hasPermission,
        login,
        logout,
        reset,
    }
})
