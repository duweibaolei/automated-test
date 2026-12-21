/**
 * 任务中心跨子功能公共配置：浏览器、并发、重试与 CRON 预设
 *
 * @Author ByDWL
 */
import type {SelectOption} from '@/types/common'
import {BROWSER_TYPE} from '@/constants/task'

// 浏览器展示名
export const BROWSER_LABEL: Record<string, string> = {
    [BROWSER_TYPE.CHROMIUM]: 'Chrome',
    [BROWSER_TYPE.FIREFOX]: 'Firefox',
    [BROWSER_TYPE.WEBKIT]: 'Safari',
    [BROWSER_TYPE.EDGE]: 'Edge',
    [BROWSER_TYPE.API]: 'API',
    [BROWSER_TYPE.ANDROID]: 'Android',
    [BROWSER_TYPE.IOS]: 'iOS',
}

// 浏览器选项
export const BROWSER_OPTIONS: SelectOption<string>[] = [
    {label: 'Chrome', value: BROWSER_TYPE.CHROMIUM},
    {label: 'Firefox', value: BROWSER_TYPE.FIREFOX},
    {label: 'Safari', value: BROWSER_TYPE.WEBKIT},
    {label: 'Edge', value: BROWSER_TYPE.EDGE},
]

// 并发数选项
export const CONCURRENCY_OPTIONS: SelectOption<number>[] = [
    {label: '1 (串行)', value: 1},
    {label: '2', value: 2},
    {label: '4', value: 4},
    {label: '8', value: 8},
]

// 失败重试次数选项
export const RETRY_OPTIONS: SelectOption<number>[] = [
    {label: '0 (不重试)', value: 0},
    {label: '1', value: 1},
    {label: '2', value: 2},
    {label: '3', value: 3},
]

// CRON 预设
export const CRON_PRESETS: SelectOption<string>[] = [
    {label: '每日凌晨 2 点', value: '0 0 2 * * ?'},
    {label: '每周日 1:30', value: '0 30 1 ? * SUN'},
    {label: '每 30 分钟', value: '0 */30 * * * ?'},
    {label: '每小时 15 分', value: '0 15 * * * ?'},
    {label: '每月 1 号 6 点', value: '0 0 6 1 * ?'},
]
