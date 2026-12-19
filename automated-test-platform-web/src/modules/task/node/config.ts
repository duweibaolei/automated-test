/**
 * 执行节点筛选、统计与表单配置
 *
 * @Author ByDWL
 */
import type {SelectOption, StatCardItem} from '@/types/common'
import type {StatusMeta} from '@/utils/status'
import {EXEC_NODE_STATUS_META, metaOf} from '@/utils/status'
import {NODE_STATUS} from '@/constants/status'
import {DEFAULT_BROWSER_TYPE} from '@/constants/task'
import type {ExecNodeFormState, ExecNodeOverview, ExecNodeStatus} from '../shared/types'

// 执行节点筛选
export type ExecNodeFilter = 'all' | 'online' | 'offline' | 'busy' | 'disabled'

// 执行节点筛选选项
export const NODE_FILTER_OPTIONS: SelectOption<ExecNodeFilter>[] = [
    {label: '全部节点', value: FILTER_ALL_VALUE},
    {label: '在线', value: 'online'},
    {label: '离线', value: 'offline'},
    {label: '繁忙', value: 'busy'},
    {label: '已停用', value: 'disabled'},
]

// 执行节点统计卡
export function buildNodeOverviewCards(overview: ExecNodeOverview): StatCardItem[] {
    return [
        {label: '节点总数', value: overview.total},
        {label: '健康节点', value: overview.healthy},
        {label: '停用节点', value: overview.disabled},
        {label: '排队执行', value: overview.queuedExecutions},
        {
            label: '总并发 / 在跑',
            value: `${overview.runningExecutions} / ${overview.totalConcurrency}`,
        },
    ]
}

// 执行节点状态标签，未知状态回退为健康
export function execNodeStatusMeta(status?: ExecNodeStatus | null): StatusMeta {
    return metaOf(EXEC_NODE_STATUS_META, status ?? NODE_STATUS.HEALTHY)
}

// 节点负载百分比（四舍五入取整，限制在 0-100）
export function nodeLoadPercent(inFlight?: number | null, maxConcurrent?: number | null): number {
    const capacity = Number(maxConcurrent ?? 0)
    const used = Number(inFlight ?? 0)
    if (!Number.isFinite(capacity) || capacity <= 0 || !Number.isFinite(used) || used <= 0) {
        return 0
    }
    return Math.min(100, Math.max(0, Math.round((used / capacity) * 100)))
}

// 新增执行节点默认值
export function createExecNodeForm(): ExecNodeFormState {
    return {
        nodeName: '',
        nodeHost: '',
        nodePort: 4444,
        browsers: [DEFAULT_BROWSER_TYPE],
        maxConcurrency: 4,
        heartbeatInterval: 30,
        description: '',
    }
}

// 节点筛选模型，字段名与既有 v-model:filter 状态对应
export interface NodeFilterState {
    filter: ExecNodeFilter
}

// 按钮式单选筛选沿用 solid 按钮样式
export const NODE_FILTER_FIELDS: FieldSchema<NodeFilterState>[] = [
    {
        name: 'filter',
        type: 'radio',
        options: NODE_FILTER_OPTIONS,
        props: {buttonStyle: 'solid', optionType: 'button'},
    },
]

// 构造执行节点表单字段；主机与端口保持 14/10 栅格，浏览器多选仍使用原选项
export function createExecNodeFormFields(browserOptions: SelectOption<string>[]): FieldSchema<ExecNodeFormState>[] {
    return [
        {
            name: 'nodeName',
            label: '节点名称',
            required: true,
            placeholder: '例如：Node-07 · 备用节点',
        },
        {
            name: 'nodeHost',
            label: '主机地址',
            required: true,
            placeholder: '10.0.1.27',
            span: 14,
        },
        {
            name: 'nodePort',
            label: '端口',
            type: 'number',
            required: true,
            span: 10,
            rules: [{type: 'number', min: 1, max: 65535, message: '端口范围为 1-65535'}],
            props: {min: 1, max: 65535, style: {width: '100%'}},
        },
        {
            name: 'browsers',
            label: '支持的浏览器类型（多选）',
            type: 'checkbox',
            options: browserOptions,
        },
        {
            name: 'maxConcurrency',
            label: '最大并发数',
            type: 'number',
            required: true,
            span: 12,
            rules: [{type: 'number', min: 1, max: 64, message: '并发数为 1-64 的正整数'}],
            props: {min: 1, max: 64, style: {width: '100%'}},
        },
        {
            name: 'heartbeatInterval',
            label: '心跳间隔（秒）',
            type: 'number',
            span: 12,
            props: {min: 5, max: 300, style: {width: '100%'}},
        },
        {
            name: 'description',
            label: '节点描述',
            type: 'textarea',
            placeholder: '用途说明',
            props: {rows: 2},
        },
    ]
}
