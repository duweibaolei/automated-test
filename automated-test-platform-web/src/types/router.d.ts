/**
 * 路由元信息类型扩展
 *
 * @Author ByDWL
 */
import 'vue-router'

declare module 'vue-router' {
    interface RouteMeta {
        // 页面标题
        title: string
        // 是否需要登录
        requiresAuth?: boolean
        // 是否在侧边栏展示
        menu?: boolean
        // 访问该路由所需的权限码
        permission?: string
    }
}

export {}
