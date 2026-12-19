/**
 * 认证相关类型，与后端 AuthController 、 LoginVO 、 TokenVO 一致
 *
 * @Author ByDWL
 */

// 登录请求
export interface LoginPayload {
    username: string
    password: string
}

// 登录响应，对应 LoginVO
export interface LoginResult {
    token: string
    tokenType: string
    expiresIn: number
    userId: Id
    username: string
    nickname: string
}

// 刷新 Token 响应，对应 TokenVO
export interface TokenResult {
    token: string
    tokenType: string
    expiresIn: number
}

// 当前登录用户（本地缓存）
export interface CurrentUser {
    userId: Id
    username: string
    nickname: string
    avatar?: string
    roles?: string[]
}
