/**
 * 执行日志配置
 * 加载本地日志级别、输出目标、MQ 日志开关和路由键
 *
 * @Author ByDWL
 */

import {
    DEFAULT_EXECUTION_LOG_ROUTING_KEY,
    DEFAULT_LOG_FILE_PATH,
    DEFAULT_LOG_LEVEL,
    DEFAULT_LOG_MAX_BYTES,
    DEFAULT_LOG_PUBLISH_ENABLED,
    DEFAULT_LOG_TARGET,
    ENV_KEYS,
    LOG_TARGET,
} from '../../../constants/index.js'
import {readBool, readInt, readString} from '../../env-reader.js'

const LOG_TARGETS = new Set(Object.values(LOG_TARGET))

/**
 * 归一化日志输出目标
 * 未知取值回落 stdout，避免拼写错误导致日志完全丢失
 *
 * @param {string} value 原始取值
 * @returns {string} 合法输出目标
 */
function normalizeTarget(value) {
    return LOG_TARGETS.has(value) ? value : DEFAULT_LOG_TARGET
}

/**
 * 加载执行日志配置
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @returns {object} 日志配置
 */
export function loadLogConfig(env) {
    return {
        level: readString(env, ENV_KEYS.EXEC_LOG_LEVEL, DEFAULT_LOG_LEVEL),
        target: normalizeTarget(
            readString(env, ENV_KEYS.EXEC_LOG_TARGET, DEFAULT_LOG_TARGET),
        ),
        filePath: readString(
            env,
            ENV_KEYS.EXEC_LOG_FILE,
            DEFAULT_LOG_FILE_PATH,
        ),
        maxBytes: readInt(
            env,
            ENV_KEYS.EXEC_LOG_MAX_BYTES,
            DEFAULT_LOG_MAX_BYTES,
        ),
        publishEnabled: readBool(
            env,
            ENV_KEYS.EXEC_LOG_PUBLISH_ENABLED,
            DEFAULT_LOG_PUBLISH_ENABLED,
        ),
        routingKey: readString(
            env,
            ENV_KEYS.EXECUTION_LOG_ROUTING_KEY,
            DEFAULT_EXECUTION_LOG_ROUTING_KEY,
        ),
    }
}
