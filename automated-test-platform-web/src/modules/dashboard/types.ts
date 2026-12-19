/**
 * 工作台类型（首页为聚合视图，后端暂无对应接口，数据来自静态演示）
 *
 * @Author ByDWL
 */
import type {Id} from '@/types/common'

// 顶部统计卡片
export interface DashboardStat {
    key: string
    label: string
    value: string
    extra: string
    trend?: 'up' | 'down' | 'none'
    icon: string
}

// 业务模块入口
export interface ModuleEntry {
    key: string
    title: string
    description: string
    path: string
    tags: string[]
    icon: string
}

// 最近活动
export interface ActivityItem {
    id: Id
    title: string
    time: string
    trigger: string
    statusLabel: string
    statusType: 'success' | 'processing' | 'warning' | 'error' | 'default'
}

// 首页趋势数据
export interface TrendPoint {
    date: string
    value: number
}
