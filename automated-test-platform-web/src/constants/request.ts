/**
 * 请求层常量
 * 对应 axios 封装的默认配置与响应码约定
 *
 * @Author ByDWL
 */

// 默认接口前缀（VITE_API_BASE_URL 未配置时使用）
export const DEFAULT_API_BASE_URL = '/api'

// 默认请求超时毫秒数（VITE_REQUEST_TIMEOUT 未配置时使用）
export const DEFAULT_REQUEST_TIMEOUT_MS = 30000

// 后端响应成功码
export const SUCCESS_CODE = 200

// HTTP 未认证状态码
export const HTTP_STATUS_UNAUTHORIZED = 401

// 认证类业务错误码列表，对应后端 ErrorCode 枚举（401 未认证、1004/1005 Token 失效）
export const AUTH_ERROR_CODE_LIST = [HTTP_STATUS_UNAUTHORIZED, 1004, 1005]

// Authorization 认证请求头名称
export const AUTHORIZATION_HEADER = 'Authorization'

// Bearer 令牌前缀
export const BEARER_TOKEN_PREFIX = 'Bearer '
