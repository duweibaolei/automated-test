/**
 * 环境变量与模块类型声明
 *
 * @Author ByDWL
 */
/// <reference types="vite/client" />
declare module '*.vue' {
    import type {DefineComponent} from 'vue'
    const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
    export default component
}

interface ImportMetaEnv {
    // 应用标题
    readonly VITE_APP_TITLE: string
    // 请求基地址
    readonly VITE_API_BASE_URL: string
    // 请求超时（毫秒）
    readonly VITE_REQUEST_TIMEOUT: string
    // 开发环境代理目标
    readonly VITE_PROXY_TARGET?: string
    // 开发服务器端口
    readonly VITE_DEV_PORT?: string
}

interface ImportMeta {
    readonly env: ImportMetaEnv
}
