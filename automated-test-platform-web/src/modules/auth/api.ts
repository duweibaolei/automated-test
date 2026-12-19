/**
 * 认证接口，对应后端 auth 动作提供器
 *
 * @Author ByDWL
 */

// 用户登录，匿名调用开放 JSON 动作入口
export function login(payload: LoginPayload): Promise<LoginResult> {
    return request<LoginResult>({
        url: '/open-actions',
        method: 'POST',
        data: {action: 'auth.login', payload},
    })
}

// 退出登录，Token 由请求拦截器注入
export function logout(): Promise<void> {
    return actionRequest<void>('auth.logout', {})
}

// 查询当前用户权限码
export function getMyPermissions(): Promise<string[]> {
    return actionRequest<string[]>('auth.permissions', {})
}
