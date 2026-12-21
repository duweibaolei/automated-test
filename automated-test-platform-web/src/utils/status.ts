/**
 * 状态字典与展示元数据
 *
 * @Author ByDWL
 */
import type {ResourceType} from '@/modules/system/role/types'
import type {PassRateLevel} from '@/constants/report'
import {PASS_RATE_COLORS, PASS_RATE_THRESHOLDS} from '@/constants/report'
import {ENABLE_STATUS} from '@/constants/status'
import {ACTION_TYPE, ASSERT_TYPE, LOCATOR_TYPE} from '@/constants/testcase'

// 标签展示元数据
export interface StatusMeta {
    label: string
    color: string
}

// 取状态元数据，未知值回退为原始值
export function metaOf<K extends string>(map: Record<K, StatusMeta>, key?: K | null): StatusMeta {
    if (key && key in map) {
        return map[key]
    }
    return {label: key ?? '-', color: 'default'}
}

// 取状态元数据，缺失或未知值统一显示「未知」
export function metaOfOrUnknown<K extends string>(map: Record<K, StatusMeta>, key?: K | null): StatusMeta {
    if (key && key in map) {
        return map[key]
    }
    return {label: '未知', color: 'default'}
}

export const ENABLE_STATUS_META: Record<'0' | '1', StatusMeta> = {
    '1': {label: '启用', color: 'success'},
    '0': {label: '停用', color: 'default'},
}

export function enableStatusMeta(status?: EnableStatus | null): StatusMeta {
    return status === ENABLE_STATUS.ENABLED ? ENABLE_STATUS_META['1'] : ENABLE_STATUS_META['0']
}

export const CASE_STATUS_META: Record<CaseStatus, StatusMeta> = {
    active: {label: '正常', color: 'success'},
    unstable: {label: '不稳定', color: 'warning'},
    disabled: {label: '失效', color: 'default'},
    draft: {label: '草稿', color: 'processing'},
}

export const CASE_SOURCE_META: Record<CaseSource, StatusMeta> = {
    auto: {label: 'AI 生成', color: 'blue'},
    manual: {label: '手动录入', color: 'default'},
    hybrid: {label: '混合', color: 'purple'},
    imported: {label: '外部导入', color: 'cyan'},
}

export const CASE_PRIORITY_META: Record<CasePriority, StatusMeta> = {
    P0: {label: 'P0', color: 'red'},
    P1: {label: 'P1', color: 'orange'},
    P2: {label: 'P2', color: 'default'},
}

export const RISK_LEVEL_META: Record<RiskLevel, StatusMeta> = {
    high: {label: '高风险', color: 'error'},
    medium: {label: '中风险', color: 'warning'},
    low: {label: '低风险', color: 'success'},
}

export const ANALYSIS_STATUS_META: Record<AnalysisStatus, StatusMeta> = {
    pending: {label: '待执行', color: 'default'},
    running: {label: '分析中', color: 'processing'},
    completed: {label: '已完成', color: 'success'},
    failed: {label: '失败', color: 'error'},
}

export const SCOPE_TYPE_META: Record<ScopeType, StatusMeta> = {
    frontend_page: {label: '前端页面', color: 'blue'},
    frontend_component: {label: '前端组件', color: 'cyan'},
    backend_api: {label: '后端接口', color: 'geekblue'},
    backend_service: {label: '后端服务', color: 'purple'},
    database_table: {label: '数据库表', color: 'gold'},
}

export const IMPACT_KIND_META: Record<ImpactKind, StatusMeta> = {
    changed_file: {label: '变更文件', color: 'red'},
    direct_dependent: {label: '直接依赖', color: 'orange'},
    transitive_dependent: {label: '传递依赖', color: 'gold'},
    symbol: {label: '声明符号', color: 'default'},
    changed_symbol: {label: '改动符号', color: 'blue'},
    manual_added: {label: '人工新增', color: 'purple'},
    unknown: {label: '影响类型未知', color: 'default'},
}

export const AFFECTED_TYPE_META: Record<AffectedType, StatusMeta> = {
    added: {label: '新增影响', color: 'blue'},
    modified: {label: '修改影响', color: 'orange'},
    deleted: {label: '删除影响', color: 'red'},
    risk_affected: {label: '风险影响', color: 'purple'},
}

export const HANDLING_STATUS_META: Record<HandlingStatus, StatusMeta> = {
    pending: {label: '待处理', color: 'warning'},
    tested: {label: '已测试', color: 'success'},
    bypassed: {label: '已绕过', color: 'default'},
}

export const AUTOMATION_STATUS_META: Record<AutomationStatus, StatusMeta> = {
    automated: {label: '已自动化', color: 'success'},
    partial: {label: '部分自动化', color: 'warning'},
    manual: {label: '未自动化', color: 'default'},
    unknown: {label: '未知', color: 'default'},
}

export const RECOMMENDED_ACTION_META: Record<RecommendedAction, StatusMeta> = {
    none: {label: '无需处理', color: 'default'},
    create_case: {label: '新建用例', color: 'blue'},
    update_case: {label: '更新用例', color: 'orange'},
    archive_case: {label: '归档用例', color: 'default'},
    review_and_test: {label: '评审并回归测试', color: 'purple'},
}

export const TASK_STATUS_META: Record<TaskStatus, StatusMeta> = {
    pending: {label: '等待中', color: 'default'},
    running: {label: '执行中', color: 'processing'},
    paused: {label: '已暂停', color: 'warning'},
    completed: {label: '已完成', color: 'success'},
    failed: {label: '失败', color: 'error'},
    cancelled: {label: '已取消', color: 'default'},
}

export const EXECUTION_STATUS_META: Record<ExecutionStatus, StatusMeta> = {
    pending: {label: '等待中', color: 'default'},
    running: {label: '执行中', color: 'processing'},
    passed: {label: '通过', color: 'success'},
    failed: {label: '失败', color: 'error'},
    skipped: {label: '跳过', color: 'default'},
    error: {label: '异常', color: 'error'},
}

export const TRIGGER_SOURCE_META: Record<TaskTriggerSource, StatusMeta> = {
    auto: {label: '变更自动', color: 'blue'},
    manual: {label: '手动触发', color: 'default'},
    scheduled: {label: '定时任务', color: 'purple'},
}

export const EXEC_NODE_STATUS_META: Record<ExecNodeStatus, StatusMeta> = {
    healthy: {label: '健康', color: 'success'},
    offline: {label: '离线', color: 'default'},
    busy: {label: '繁忙', color: 'warning'},
    disabled: {label: '已停用', color: 'default'},
}

export const REPORT_TYPE_META: Record<ReportType, StatusMeta> = {
    task: {label: '任务报告', color: 'blue'},
    link: {label: '链路分析', color: 'purple'},
    change: {label: '变更质量', color: 'geekblue'},
}

export const REPORT_STATUS_META: Record<ReportStatus, StatusMeta> = {
    draft: {label: '草稿', color: 'default'},
    published: {label: '已发布', color: 'success'},
}

export const FAILURE_REASON_META: Record<FailureReason, StatusMeta> = {
    bug: {label: '业务缺陷', color: 'error'},
    flaky: {label: '用例失效', color: 'warning'},
    env: {label: '环境问题', color: 'default'},
}

export const DEFECT_SEVERITY_META: Record<DefectSeverity, StatusMeta> = {
    critical: {label: '严重', color: 'error'},
    major: {label: '重要', color: 'warning'},
    minor: {label: '一般', color: 'default'},
    trivial: {label: '轻微', color: 'default'},
}

export const DEFECT_STATUS_META: Record<DefectStatus, StatusMeta> = {
    open: {label: '待解决', color: 'error'},
    resolved: {label: '已解决', color: 'success'},
    closed: {label: '已关闭', color: 'default'},
    reopened: {label: '重新打开', color: 'warning'},
    deferred: {label: '延期处理', color: 'default'},
    wont_fix: {label: '不予处理', color: 'default'},
}

export const ACTION_TYPE_META: Record<ActionType, StatusMeta> = {
    [ACTION_TYPE.CLICK]: {label: '点击', color: 'blue'},
    [ACTION_TYPE.FILL]: {label: '输入', color: 'cyan'},
    [ACTION_TYPE.SELECT]: {label: '选择', color: 'purple'},
    [ACTION_TYPE.WAIT_FOR]: {label: '等待', color: 'gold'},
    [ACTION_TYPE.HOVER]: {label: '悬停', color: 'geekblue'},
    [ACTION_TYPE.SCROLL]: {label: '滚动', color: 'default'},
    [ACTION_TYPE.NAVIGATE]: {label: '跳转', color: 'green'},
    [ACTION_TYPE.ASSERT]: {label: '断言', color: 'orange'},
}

export const ASSERT_TYPE_META: Record<AssertType, StatusMeta> = {
    [ASSERT_TYPE.URL_CONTAINS]: {label: '地址包含', color: 'blue'},
    [ASSERT_TYPE.VISIBLE]: {label: '元素可见', color: 'green'},
    [ASSERT_TYPE.TEXT_MATCH]: {label: '文本匹配', color: 'purple'},
    [ASSERT_TYPE.VALUE_CONTAINS]: {label: '值包含', color: 'cyan'},
    [ASSERT_TYPE.ATTRIBUTE]: {label: '属性断言', color: 'gold'},
}

export const LOCATOR_TYPE_META: Record<LocatorType, StatusMeta> = {
    [LOCATOR_TYPE.CSS]: {label: 'CSS', color: 'blue'},
    [LOCATOR_TYPE.XPATH]: {label: 'XPath', color: 'purple'},
    [LOCATOR_TYPE.ID]: {label: 'ID', color: 'green'},
    [LOCATOR_TYPE.DATA_TESTID]: {label: 'data-testid 属性', color: 'cyan'},
    [LOCATOR_TYPE.NAME]: {label: 'name 属性', color: 'gold'},
}

export const LINK_NODE_TYPE_META: Record<LinkNodeType, StatusMeta> = SCOPE_TYPE_META

export const RESOURCE_TYPE_META: Record<ResourceType, StatusMeta> = {
    menu: {label: '菜单', color: 'blue'},
    button: {label: '按钮', color: 'green'},
    api: {label: '接口', color: 'purple'},
}

// 标签颜色（原型中的中文色名 → Ant Design 颜色）
export const TAG_COLOR_MAP: Record<string, string> = {
    蓝: 'blue',
    绿: 'green',
    橙: 'orange',
    红: 'red',
    紫: 'purple',
}

// 判定通过率级别
export function passRateLevel(rate: number): PassRateLevel {
    if (rate >= PASS_RATE_THRESHOLDS.healthy) {
        return 'healthy'
    }
    return rate >= PASS_RATE_THRESHOLDS.risk ? 'risk' : 'abnormal'
}

// 通过率颜色
export function passRateColor(rate: number): string {
    return PASS_RATE_COLORS[passRateLevel(rate)]
}

// 工具调用状态元数据（Agent 编排留痕）
export const TOOL_CALL_STATUS_META: Record<'success' | 'error', StatusMeta> = {
    [TOOL_CALL_STATUS.SUCCESS]: {label: '成功', color: 'green'},
    [TOOL_CALL_STATUS.ERROR]: {label: '失败', color: 'red'},
}

// 定位策略元数据（主定位器 / 备用定位器）
export const LOCATOR_STRATEGY_META: Record<'primary' | 'backup', StatusMeta> = {
    [LOCATOR_STRATEGY.PRIMARY]: {label: '主定位', color: 'default'},
    [LOCATOR_STRATEGY.BACKUP]: {label: '备用定位', color: 'orange'},
}

// 执行节点徽标状态映射（disabled 展示为普通态，其余为活跃态）
export function execNodeBadgeStatus(status: string): 'normal' | 'active' {
    return status === NODE_STATUS.DISABLED ? 'normal' : 'active'
}
