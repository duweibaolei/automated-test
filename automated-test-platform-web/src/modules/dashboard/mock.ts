/**
 * 工作台静态演示数据
 *
 * 数据取自原型 index.html；后端暂无聚合接口。
 *
 * @Author ByDWL
 */
import {ROUTE_PATHS} from '@/constants/route'

export const DASHBOARD_STATS: DashboardStat[] = [
    {key: 'changes', label: '本周变更分析', value: '47', extra: '↑ 12% 较上周', trend: 'up', icon: 'search'},
    {
        key: 'cases',
        label: '测试用例总数',
        value: '1,286',
        extra: '自动 892 · 手动 394',
        trend: 'none',
        icon: 'experiment',
    },
    {key: 'running', label: '执行中任务', value: '3', extra: '自动 2 · 手动 1', trend: 'none', icon: 'thunderbolt'},
    {key: 'passRate', label: '本周通过率', value: '94.2%', extra: '↑ 2.1% 较上周', trend: 'up', icon: 'report'},
]

export const MODULE_ENTRIES: ModuleEntry[] = [
    {
        key: 'analysis',
        title: '代码变更分析',
        description:
            '自动同步 Git 提交记录，展示影响范围与 AI 风险评级；支持手动选择提交范围发起分析、录入变更说明、调整风险等级',
        path: ROUTE_PATHS.ANALYSIS,
        tags: ['自动驱动', '手动触发'],
        icon: 'search',
    },
    {
        key: 'testcases',
        title: '测试用例与业务链路',
        description:
            'AI 自动生成测试用例与断言，变更自动标记受影响用例；支持手动可视化步骤编排、维护元素库、配置业务链路',
        path: ROUTE_PATHS.TESTCASES,
        tags: ['自动生成', '手动编排'],
        icon: 'experiment',
    },
    {
        key: 'tasks',
        title: '测试任务中心',
        description: '变更自动生成精准回归任务；支持手动选择用例集/业务链路创建任务，配置执行环境、并发数、重试策略',
        path: ROUTE_PATHS.TASKS,
        tags: ['自动触发', '手动创建'],
        icon: 'thunderbolt',
    },
    {
        key: 'reports',
        title: '质量报告中心',
        description: '自动生成测试报告与 AI 根因分析；支持手动标记失败原因、录入缺陷、调整结论、导出报告',
        path: ROUTE_PATHS.REPORTS,
        tags: ['自动生成', '手动补充'],
        icon: 'report',
    },
]

export const RECENT_ACTIVITIES: ActivityItem[] = [
    {
        id: '1',
        title: 'Webhook 触发变更分析 — feature/user-auth 分支 3 个新提交',
        time: '2 分钟前',
        trigger: '自动触发',
        statusLabel: '分析中',
        statusType: 'processing',
    },
    {
        id: '2',
        title: '回归任务 #1024 执行完成 — 28/30 用例通过',
        time: '15 分钟前',
        trigger: '自动触发',
        statusLabel: '通过',
        statusType: 'success',
    },
    {
        id: '3',
        title: '用户 Admin 手动创建测试任务 — 登录模块专项验证',
        time: '30 分钟前',
        trigger: '手动触发',
        statusLabel: '执行中',
        statusType: 'processing',
    },
    {
        id: '4',
        title: '用例 TC-0256 元素定位失败 — 已自动尝试备份定位策略',
        time: '1 小时前',
        trigger: '自动触发',
        statusLabel: '不稳定',
        statusType: 'warning',
    },
    {
        id: '5',
        title: '用户 Tester 手动录入 5 条新用例 — 订单模块',
        time: '2 小时前',
        trigger: '手动操作',
        statusLabel: '已入库',
        statusType: 'default',
    },
]
