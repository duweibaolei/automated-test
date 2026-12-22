/**
 * 执行节点标签页状态
 * 职责：维护节点筛选、节点列表与概览、弹性伸缩配置，以及节点注册/编辑/心跳/启停/删除编排
 *
 * @Author ByDWL
 */
import type {ExecNode, ExecNodeFilter, ExecNodeFormState, ExecNodeOverview, ExecScalingConfig} from '../../shared/types'

// 空节点概览
function emptyNodeOverview(): ExecNodeOverview {
    return {
        total: 0,
        healthy: 0,
        disabled: 0,
        offline: 0,
        totalConcurrency: 0,
        runningExecutions: 0,
        queuedExecutions: 0,
        minInstances: DEFAULT_MIN_INSTANCES,
        maxInstances: DEFAULT_MAX_INSTANCES,
        nodes: [],
    }
}

export function useExecNodes() {
    // 执行节点状态
    const nodes = ref<ExecNode[]>([])
    const nodeFilter = ref<ExecNodeFilter>(FILTER_ALL_VALUE)
    const nodeLoading = ref(false)
    const nodeOverview = ref<ExecNodeOverview>(emptyNodeOverview())
    const scalingConfig = ref<ExecScalingConfig>({
        minInstances: DEFAULT_MIN_INSTANCES,
        maxInstances: DEFAULT_MAX_INSTANCES,
    })

    // 节点弹窗状态，editingNode 为空表示新增
    const nodeModalOpen = ref(false)
    const editingNode = ref<ExecNode | null>(null)

    const filteredNodes = computed(() => {
        const map: Record<ExecNodeFilter, (node: ExecNode) => boolean> = {
            all: () => true,
            online: (node) => node.status === NODE_STATUS.HEALTHY || node.status === NODE_STATUS.BUSY,
            offline: (node) => node.status === NODE_STATUS.OFFLINE,
            busy: (node) => node.status === NODE_STATUS.BUSY,
            disabled: (node) => node.status === NODE_STATUS.DISABLED,
        }
        return nodes.value.filter(map[nodeFilter.value])
    })

    // 加载执行节点与概览，并把运行态在飞数合并到节点卡片
    async function loadNodes(): Promise<void> {
        nodeLoading.value = true
        try {
            const [rows, overview] = await Promise.all([listExecNodes(), getExecNodeOverview().catch(() => null)])
            if (overview) {
                nodeOverview.value = overview
                const runtime = new Map(overview.nodes.map((item) => [item.id, item] as const))
                nodes.value = rows.map((node) => ({
                    ...node,
                    inFlight: runtime.get(node.id)?.inFlight ?? 0,
                }))
            } else {
                nodes.value = rows
            }
        } catch {
            nodes.value = []
        } finally {
            nodeLoading.value = false
        }
    }

    // 加载伸缩配置
    async function loadScalingConfig(): Promise<void> {
        try {
            scalingConfig.value = await getScalingConfig()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 保存伸缩配置并刷新概览
    async function saveScalingConfig(payload: { minInstances: number; maxInstances: number }): Promise<void> {
        try {
            await updateScalingConfig(payload)
            message.success('实例数配置已保存')
            await Promise.all([loadScalingConfig(), loadNodes()])
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 打开新增节点弹窗
    function openCreateNode(): void {
        editingNode.value = null
        nodeModalOpen.value = true
    }

    // 注册或更新执行节点
    async function submitNodeForm(form: ExecNodeFormState): Promise<void> {
        if (!form.nodeName.trim() || !form.nodeHost.trim()) {
            message.warning('请填写节点名称与主机地址')
            return
        }
        try {
            const payload = {
                nodeName: form.nodeName,
                nodeHost: form.nodeHost,
                nodePort: form.nodePort,
                browsers: form.browsers,
                maxConcurrency: form.maxConcurrency,
            }
            if (editingNode.value) {
                await updateExecNode(editingNode.value.id, payload)
                message.success('执行节点已更新')
            } else {
                await registerExecNode(payload)
                message.success('执行节点已注册')
            }
            nodeModalOpen.value = false
            editingNode.value = null
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 执行节点操作
    async function checkNode(node: ExecNode): Promise<void> {
        try {
            await heartbeatExecNode(node.id)
            message.success(`已向 ${node.nodeName} 发送心跳`)
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    async function checkAllNodes(): Promise<void> {
        const targets = nodes.value.filter((node) => node.status !== NODE_STATUS.DISABLED)
        if (targets.length === 0) {
            return
        }
        try {
            await Promise.all(targets.map((node) => heartbeatExecNode(node.id)))
            message.success('已批量发送心跳检测')
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 启用节点
    async function enableNode(node: ExecNode): Promise<void> {
        try {
            await enableExecNode(node.id)
            message.success(`${node.nodeName} 已启用`)
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 停用节点
    async function disableNode(node: ExecNode): Promise<void> {
        try {
            await disableExecNode(node.id)
            message.success(`${node.nodeName} 已停用`)
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    // 打开编辑节点弹窗
    function editNode(node: ExecNode): void {
        editingNode.value = node
        nodeModalOpen.value = true
    }

    // 删除执行节点
    async function removeNode(node: ExecNode): Promise<void> {
        try {
            await deleteExecNode(node.id)
            message.success(`${node.nodeName} 已删除`)
            await loadNodes()
        } catch {
            // 统一请求层已提示错误
        }
    }

    return {
        nodes: filteredNodes,
        nodeFilter,
        nodeLoading,
        nodeOverview,
        scalingConfig,
        nodeModalOpen,
        editingNode,
        openCreateNode,
        submitNodeForm,
        loadNodes,
        loadScalingConfig,
        saveScalingConfig,
        checkNode,
        checkAllNodes,
        enableNode,
        disableNode,
        editNode,
        removeNode,
    }
}
