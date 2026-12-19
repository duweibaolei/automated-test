/**
 * 权限树转换
 * 职责：权限节点的计数、ID 收集与 a-tree 节点结构转换
 *
 * @Author ByDWL
 */
import type {PermissionNode} from './types'

// 权限树节点（a-tree 需要 key/title/children）
export interface PermissionTreeNode {
    key: Id
    title: string
    children?: PermissionTreeNode[]
}

// 权限节点计数
export function countPermissionNodes(nodes?: PermissionNode[]): number {
    if (!nodes?.length) {
        return 0
    }
    return nodes.reduce((total, node) => total + 1 + countPermissionNodes(node.children), 0)
}

// 收集权限 ID（含子节点）
export function collectPermissionIds(nodes?: PermissionNode[]): Id[] {
    if (!nodes?.length) {
        return []
    }
    return nodes.flatMap((node) => [node.id, ...collectPermissionIds(node.children)])
}

// 收集叶子权限 ID，父级由树组件自动推导半选
export function collectLeafPermissionIds(nodes?: PermissionNode[]): Id[] {
    if (!nodes?.length) {
        return []
    }
    return nodes.flatMap((node) => (node.children?.length ? collectLeafPermissionIds(node.children) : [node.id]))
}

// 转换为 a-tree 节点
export function toPermissionTreeNodes(nodes: PermissionNode[]): PermissionTreeNode[] {
    return nodes.map((node) => ({
        key: node.id,
        title: `${node.permissionName} (${node.permissionCode})`,
        children: node.children?.length ? toPermissionTreeNodes(node.children) : undefined,
    }))
}
