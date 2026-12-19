/**
 * Axios 请求封装
 * 统一注入 Bearer Token
 * 统一解包后端 R<T> 响应（code === 200 视为成功）
 * Token 失效时自动调用 auth.refresh 开放动作（并发请求共享同一次刷新）
 * 刷新失败则清理登录态并通知路由层跳转登录页
 *
 * @Author ByDWL
 */
import {AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX, HTTP_STATUS_UNAUTHORIZED} from '@/constants/request'

const baseURL = import.meta.env.VITE_API_BASE_URL || DEFAULT_API_BASE_URL
const timeout = Number(import.meta.env.VITE_REQUEST_TIMEOUT || DEFAULT_REQUEST_TIMEOUT_MS)

// 认证类错误码集合，对应后端 ErrorCode 枚举
const AUTH_ERROR_CODES = new Set(AUTH_ERROR_CODE_LIST)

// 可重试的请求配置
interface RetryableConfig extends AxiosRequestConfig {
    _retried?: boolean
}

// 业务异常
export class ApiError extends Error {
    constructor(
        public readonly code: number,
        text: string,
    ) {
        super(text)
        this.name = 'ApiError'
    }
}

const http = axios.create({baseURL, timeout})

http.interceptors.request.use((config) => {
    const token = getAccessToken()
    if (token) {
        config.headers[AUTHORIZATION_HEADER] = `${BEARER_TOKEN_PREFIX}${token}`
    }
    return config
})

// 刷新中的 Promise，避免并发刷新
let refreshPromise: Promise<string> | null = null

async function refreshAccessToken(): Promise<string> {
    const oldToken = getAccessToken()
    if (!oldToken) {
        throw new ApiError(HTTP_STATUS_UNAUTHORIZED, '登录已失效，请重新登录')
    }
    const response = await axios.post<R<TokenResult>>(
        `${baseURL}/open-actions`,
        {
            action: 'auth.refresh',
            payload: {},
        },
        {
            headers: {[AUTHORIZATION_HEADER]: `${BEARER_TOKEN_PREFIX}${oldToken}`},
            timeout,
        },
    )
    const body = response.data
    if (body.code !== SUCCESS_CODE || !body.data?.token) {
        throw new ApiError(body.code, body.message || '访问令牌刷新失败')
    }
    setAccessToken(body.data.token)
    return body.data.token
}

// 登录态彻底失效回调，由路由层注入
let sessionExpiredHandler: (() => void) | null = null

// 注册登录态失效回调
export function onSessionExpired(handler: () => void): void {
    sessionExpiredHandler = handler
}

// 登录态彻底失效
function handleSessionExpired(): void {
    clearAuth()
    sessionExpiredHandler?.()
}

// 判断错误是否属于认证失效：业务认证码或 HTTP 401
function isAuthFailure(error: unknown): boolean {
    if (error instanceof ApiError) {
        return error.code === HTTP_STATUS_UNAUTHORIZED || AUTH_ERROR_CODES.has(error.code)
    }
    return (error as AxiosError | undefined)?.response?.status === HTTP_STATUS_UNAUTHORIZED
}

// 刷新后重放原请求
async function retryWithNewToken(config: RetryableConfig): Promise<AxiosResponse> {
    if (config._retried) {
        handleSessionExpired()
        throw new ApiError(HTTP_STATUS_UNAUTHORIZED, '登录已失效，请重新登录')
    }
    config._retried = true
    try {
        if (!refreshPromise) {
            refreshPromise = refreshAccessToken().finally(() => {
                refreshPromise = null
            })
        }
        const token = await refreshPromise
        config.headers = {
            ...config.headers,
            [AUTHORIZATION_HEADER]: `${BEARER_TOKEN_PREFIX}${token}`,
        }
        return await http.request(config)
    } catch (error) {
        // 仅认证失效才清理登录态；刷新网络错误、超时与重放非认证错误保持登录态并抛出原错误
        if (isAuthFailure(error)) {
            handleSessionExpired()
        }
        throw error
    }
}

// 读取 Blob 文本，兼容未实现 Blob.text 的运行环境
function readBlobText(blob: Blob): Promise<string> {
    return new Promise((resolve, reject) => {
        const reader = new FileReader()
        reader.onload = () => resolve(String(reader.result ?? ''))
        reader.onerror = () => reject(reader.error)
        reader.readAsText(blob)
    })
}

// 下载响应为 Blob 时，业务失败仍以 JSON 形式的 R 返回，需读出后交给统一错误处理
async function readBlobErrorBody<T>(response: AxiosResponse<unknown>): Promise<R<T> | null> {
    const blob = response.data
    if (!(blob instanceof Blob)) {
        return null
    }
    const contentType = String(response.headers['content-type'] ?? blob.type ?? '')
    if (!contentType.includes('json')) {
        return null
    }
    try {
        const parsed: unknown = JSON.parse(await readBlobText(blob))
        if (parsed && typeof parsed === 'object' && typeof (parsed as R<T>).code === 'number') {
            return parsed as R<T>
        }
    } catch {
        return null
    }
    return null
}

// 处理统一响应体
async function handleBody<T>(response: AxiosResponse<R<T>>): Promise<AxiosResponse<R<T>>> {
    const raw: unknown = response.data
    const body = raw instanceof Blob ? await readBlobErrorBody<T>(response) : (raw as R<T> | undefined)
    if (!body || typeof body.code !== 'number') {
        return response
    }
    if (body.code === SUCCESS_CODE) {
        return response
    }
    if (AUTH_ERROR_CODES.has(body.code)) {
        return retryWithNewToken(response.config)
    }
    const text = body.message || '请求失败'
    message.error(text)
    throw new ApiError(body.code, text)
}

http.interceptors.response.use(
    (response) => handleBody(response),
    async (error: AxiosError<R<unknown>>) => {
        const config = error.config as RetryableConfig | undefined
        const status = error.response?.status
        const body = error.response?.data

        if (status === HTTP_STATUS_UNAUTHORIZED && config) {
            try {
                return await retryWithNewToken(config)
            } catch {
                return Promise.reject(error)
            }
        }

        const text = body?.message || error.message || '网络请求失败'
        message.error(text)
        return Promise.reject(error)
    },
)

// 发起请求并返回业务数据
export async function request<T>(config: AxiosRequestConfig): Promise<T> {
    const response = await http.request<R<T>>(config)
    return response.data.data
}

// 执行统一业务动作并返回业务数据
export function actionRequest<T>(action: string, payload: unknown = {}): Promise<T> {
    return request<T>({
        url: '/atp/actions',
        method: 'POST',
        data: {action, payload},
    })
}

// 以统一动作下载文件
export async function actionDownload(action: string, payload: unknown = {}): Promise<AxiosResponse<Blob>> {
    return http.request<Blob>({
        url: '/atp/actions',
        method: 'POST',
        data: {action, payload},
        responseType: 'blob',
    })
}

export {http, baseURL}
