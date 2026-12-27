/**
 * 节点运行配置
 * 加载节点标识、并发、协议版本、心跳与停机参数
 *
 * @Author ByDWL
 */

import os from 'node:os'

import {
    DEFAULT_EXECUTION_TIMEOUT_MS,
    DEFAULT_HEARTBEAT_INTERVAL_MS,
    DEFAULT_HEARTBEAT_ROUTING_KEY,
    DEFAULT_MAX_SCHEMA_VERSION,
    DEFAULT_NODE_CONCURRENCY,
    DEFAULT_SHUTDOWN_FINALIZE_TIMEOUT_MS,
    DEFAULT_SHUTDOWN_TIMEOUT_MS,
    ENV_KEYS,
    MIN_NODE_CONCURRENCY,
} from '../../../constants/index.js'
import {readInt, readString} from '../../env-reader.js'

/**
 * 加载节点运行配置
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @returns {object} 节点配置
 */
export function loadNodeConfig(env) {
    return {
        id: readString(env, ENV_KEYS.EXEC_NODE_ID, os.hostname()),
        concurrency: Math.max(
            MIN_NODE_CONCURRENCY,
            readInt(
                env,
                ENV_KEYS.EXEC_NODE_CONCURRENCY,
                DEFAULT_NODE_CONCURRENCY,
            ),
        ),
        maxSchemaVersion: readInt(
            env,
            ENV_KEYS.EXEC_NODE_MAX_SCHEMA_VERSION,
            DEFAULT_MAX_SCHEMA_VERSION,
        ),
        heartbeatIntervalMs: readInt(
            env,
            ENV_KEYS.EXEC_NODE_HEARTBEAT_INTERVAL_MS,
            DEFAULT_HEARTBEAT_INTERVAL_MS,
        ),
        heartbeatRoutingKey: readString(
            env,
            ENV_KEYS.EXEC_NODE_HEARTBEAT_ROUTING_KEY,
            DEFAULT_HEARTBEAT_ROUTING_KEY,
        ),
        shutdownTimeoutMs: readInt(
            env,
            ENV_KEYS.EXEC_SHUTDOWN_TIMEOUT_MS,
            DEFAULT_SHUTDOWN_TIMEOUT_MS,
        ),
        // 收尾预算独立于 drain 预算，保证浏览器关闭与待发补发有时间执行
        shutdownFinalizeTimeoutMs: readInt(
            env,
            ENV_KEYS.EXEC_SHUTDOWN_FINALIZE_TIMEOUT_MS,
            DEFAULT_SHUTDOWN_FINALIZE_TIMEOUT_MS,
        ),
        // 单条用例执行总时长上限，0 表示不限制
        executionTimeoutMs: readInt(
            env,
            ENV_KEYS.EXEC_EXECUTION_TIMEOUT_MS,
            DEFAULT_EXECUTION_TIMEOUT_MS,
        ),
    }
}
