/**
 * 权限编码常量
 * 与后端权限标识保持一致，禁止在页面中散落字符串字面量
 *
 * @Author ByDWL
 */

// Agent 会话查看权限
export const PERM_CONVERSATION = 'test:conversation'

// Agent 会话工具调用详情权限
export const PERM_CONVERSATION_DETAIL = 'test:conversation:detail'

// Agent 长期记忆查看权限
export const PERM_MEMORY = 'test:memory'

// Agent 记忆详情权限
export const PERM_MEMORY_DETAIL = 'test:memory:detail'

// 审计日志查看权限
export const PERM_AUDIT_LOG = 'system:audit:read'
