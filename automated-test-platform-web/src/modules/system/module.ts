/**
 * 系统管理业务模块清单
 *
 * @Author ByDWL
 */
import {AuditOutlined, SettingOutlined} from '@ant-design/icons-vue'
import {MENU_GROUP_KEYS} from '@/constants/menu'
import {PERM_AUDIT_LOG} from '@/constants/permission'
import {ROUTE_NAMES, ROUTE_PATHS} from '@/constants/route'
import type {BusinessModuleDefinition} from '@/types/module'

// 系统管理模块：系统设置与审计日志
export const systemModule: BusinessModuleDefinition = {
    key: 'system',
    title: '系统管理',
    routes: [
        {
            path: ROUTE_PATHS.SYSTEM,
            name: ROUTE_NAMES.SYSTEM,
            component: () => import('./SystemSettingsView.vue'),
            meta: {title: '系统设置', requiresAuth: true},
            menu: {group: MENU_GROUP_KEYS.SYSTEM, label: '系统设置', icon: SettingOutlined},
        },
        {
            path: ROUTE_PATHS.AUDIT_LOGS,
            name: ROUTE_NAMES.AUDIT_LOGS,
            component: () => import('./audit/AuditLogView.vue'),
            meta: {title: '审计日志', requiresAuth: true, permission: PERM_AUDIT_LOG},
            menu: {group: MENU_GROUP_KEYS.SYSTEM, label: '审计日志', icon: AuditOutlined},
        },
    ],
}
