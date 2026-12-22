/**
 * 执行节点、节点概览与弹性伸缩配置接口。
 *
 * @Author ByDWL
 */
import {actionRequest} from '@/api/request'
import {FIRST_PAGE_NUM} from '@/constants/common'
import {FETCH_ALL_PAGE_SIZE} from '@/constants/pagination'
import {DEFAULT_MAX_INSTANCES, DEFAULT_MIN_INSTANCES, DEFAULT_NODE_MAX_CONCURRENCY} from '@/constants/task'
import {NODE_STATUS} from '@/constants/status'
import type {Id, PageResult} from '@/types/common'
import type {BackendExecNode, BackendExecNodeOverview, BackendExecScalingConfig} from '../backend-types'
import type {BrowserType, ExecNode, ExecNodeOverview, ExecScalingConfig} from '../types'

/** 查询执行节点（后端分页，页面一次取全量） */
export async function listExecNodes(): Promise<ExecNode[]> {
    const result = await actionRequest<PageResult<BackendExecNode>>('execNode.pageNodes', {
        pageNum: FIRST_PAGE_NUM,
        pageSize: FETCH_ALL_PAGE_SIZE,
    })
    return result.data.map(toExecNode)
}

/** 注册执行节点 */
export function registerExecNode(payload: {
    nodeName: string
    nodeHost: string
    nodePort: number
    browsers: BrowserType[]
    maxConcurrency: number
}): Promise<Id> {
    return actionRequest<Id>('execNode.registerNode', {
        nodeName: payload.nodeName,
        nodeHost: payload.nodeHost,
        nodePort: payload.nodePort,
        browserTypes: payload.browsers.join(','),
        maxConcurrent: payload.maxConcurrency,
    })
}

/** 更新执行节点 */
export function updateExecNode(
    id: Id,
    payload: {
        nodeName: string
        nodeHost: string
        nodePort: number
        browsers: BrowserType[]
        maxConcurrency: number
    },
): Promise<void> {
    return actionRequest<void>('execNode.updateNode', {
        id,
        nodeName: payload.nodeName,
        nodeHost: payload.nodeHost,
        nodePort: payload.nodePort,
        browserTypes: payload.browsers.join(','),
        maxConcurrent: payload.maxConcurrency,
    })
}

/** 删除执行节点 */
export function deleteExecNode(id: Id): Promise<void> {
    return actionRequest<void>('execNode.deleteNode', {id})
}

/** 上报节点心跳 */
export function heartbeatExecNode(id: Id): Promise<void> {
    return actionRequest<void>('execNode.heartbeat', {id})
}

/** 启用执行节点 */
export function enableExecNode(id: Id): Promise<void> {
    return actionRequest<void>('execNode.toggleEnabled', {id, operation: 'enable'})
}

/** 停用执行节点 */
export function disableExecNode(id: Id): Promise<void> {
    return actionRequest<void>('execNode.toggleEnabled', {id, operation: 'disable'})
}

/** 查询执行节点概览（含运行负载与伸缩配置） */
export async function getExecNodeOverview(): Promise<ExecNodeOverview> {
    const data = await actionRequest<BackendExecNodeOverview>('execNode.overview')
    return toExecNodeOverview(data)
}

/** 查询节点弹性伸缩配置 */
export async function getScalingConfig(): Promise<ExecScalingConfig> {
    const data = await actionRequest<BackendExecScalingConfig>('execNode.scalingConfig')
    return {
        minInstances: data.minInstances ?? DEFAULT_MIN_INSTANCES,
        maxInstances: data.maxInstances ?? DEFAULT_MAX_INSTANCES,
        updatedAt: data.updatedAt ?? undefined,
    }
}

/** 更新节点弹性伸缩配置 */
export function updateScalingConfig(payload: { minInstances: number; maxInstances: number }): Promise<void> {
    return actionRequest<void>('execNode.updateScalingConfig', payload)
}

/** 后端节点概览 → 页面概览 */
function toExecNodeOverview(data: BackendExecNodeOverview): ExecNodeOverview {
    return {
        total: data.total ?? 0,
        healthy: data.healthy ?? 0,
        disabled: data.disabled ?? 0,
        offline: data.offline ?? 0,
        totalConcurrency: data.totalConcurrency ?? 0,
        runningExecutions: data.runningExecutions ?? 0,
        queuedExecutions: data.queuedExecutions ?? 0,
        minInstances: data.minInstances ?? DEFAULT_MIN_INSTANCES,
        maxInstances: data.maxInstances ?? DEFAULT_MAX_INSTANCES,
        nodes: (data.nodes ?? []).map((node) => ({
            id: node.id,
            nodeName: node.nodeName,
            status: (node.status ?? NODE_STATUS.HEALTHY) as ExecNode['status'],
            inFlight: node.inFlight ?? 0,
            maxConcurrent: node.maxConcurrent ?? DEFAULT_NODE_MAX_CONCURRENCY,
            loadPercent: node.loadPercent ?? 0,
        })),
    }
}

/** 后端节点 → 页面节点 */
function toExecNode(node: BackendExecNode): ExecNode {
    return {
        id: node.id,
        nodeName: node.nodeName,
        nodeHost: node.nodeHost,
        nodePort: node.nodePort,
        browsers: (node.browserTypes ? node.browserTypes.split(',') : []) as BrowserType[],
        maxConcurrency: node.maxConcurrent ?? DEFAULT_NODE_MAX_CONCURRENCY,
        status: (node.status ?? NODE_STATUS.HEALTHY) as ExecNode['status'],
        lastHeartbeat: node.lastHeartbeat ?? undefined,
    }
}
