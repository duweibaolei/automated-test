/**
 * 节点运行时常量
 * 维护并发、心跳、调试等待与优雅停机缺省值
 *
 * @Author ByDWL
 */

export const DEFAULT_NODE_CONCURRENCY = 2
export const MIN_NODE_CONCURRENCY = 1
export const DEFAULT_RECONNECT_DELAY_MS = 5000
export const DEFAULT_RECONNECT_MAX_DELAY_MS = 60000
export const RECONNECT_JITTER_RATIO = 0.2
export const DEFAULT_HEARTBEAT_INTERVAL_MS = 15000
export const DEFAULT_HEARTBEAT_ROUTING_KEY = 'execution.node.heartbeat'
export const DEFAULT_SHUTDOWN_TIMEOUT_MS = 60000
export const DEFAULT_SHUTDOWN_FINALIZE_TIMEOUT_MS = 15000
export const DEFAULT_EXECUTION_TIMEOUT_MS = 1800000
export const DEFAULT_DEBUG_GATE_TIMEOUT_MS = 120000
export const SEMAPHORE_DRAIN_POLL_INTERVAL_MS = 100
export const SHUTDOWN_SIGNALS = Object.freeze(['SIGINT', 'SIGTERM'])

// 待发结果队列上限，超出时丢弃最早消息并告警
export const DEFAULT_OUTBOX_MAX_ENTRIES = 500

// 取消指令可能先于执行开始到达，未跟踪的取消标记按 TTL 与容量清理
export const DEFAULT_CANCEL_PENDING_TTL_MS = 600000
export const CANCEL_PENDING_MAX_ENTRIES = 1000

export const HEARTBEAT_EVENT = Object.freeze({
    REGISTERED: 'registered',
    HEARTBEAT: 'heartbeat',
})

export const LOG_LEVEL = Object.freeze({
    DEBUG: 'debug',
    INFO: 'info',
    WARN: 'warn',
    ERROR: 'error',
})

export const DEFAULT_LOG_LEVEL = LOG_LEVEL.INFO
export const DEFAULT_LOG_PUBLISH_ENABLED = true

// 日志输出目标，stdout 由容器日志驱动采集，file 需挂载持久卷
export const LOG_TARGET = Object.freeze({
    STDOUT: 'stdout',
    FILE: 'file',
    BOTH: 'both',
})

export const DEFAULT_LOG_TARGET = LOG_TARGET.STDOUT
export const DEFAULT_LOG_FILE_PATH = 'logs/executor-node.log'
export const DEFAULT_LOG_MAX_BYTES = 10 * 1024 * 1024
