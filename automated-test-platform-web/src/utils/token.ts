/**
 * 本地登录态存储
 *
 * @Author ByDWL
 */
export function getAccessToken(): string | null {
    return localStorage.getItem(TOKEN_STORAGE_KEY)
}

export function setAccessToken(token: string): void {
    localStorage.setItem(TOKEN_STORAGE_KEY, token)
}

export function getCurrentUser(): CurrentUser | null {
    const raw = localStorage.getItem(USER_STORAGE_KEY)
    if (!raw) {
        return null
    }
    try {
        return JSON.parse(raw) as CurrentUser
    } catch {
        return null
    }
}

export function setCurrentUser(user: CurrentUser): void {
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user))
}

export function clearAuth(): void {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
    localStorage.removeItem(USER_STORAGE_KEY)
}
