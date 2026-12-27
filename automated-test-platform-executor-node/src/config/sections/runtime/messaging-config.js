/**
 * 消息与调试通道配置
 * 加载 RabbitMQ 连接、共享指令队列和节点专属调试队列
 *
 * @Author ByDWL
 */

import os from 'node:os'
import path from 'node:path'

import {
    CANCEL_QUEUE_PREFIX,
    CANCEL_ROUTING_KEY_PREFIX,
    DEBUG_CONTROL_QUEUE_PREFIX,
    DEBUG_CONTROL_ROUTING_KEY_PREFIX,
    DEBUG_EXECUTION_QUEUE_PREFIX,
    DEBUG_EXECUTION_ROUTING_KEY_PREFIX,
    DEFAULT_DEBUG_EXCHANGE,
    DEFAULT_DEBUG_GATE_TIMEOUT_MS,
    DEFAULT_EXECUTION_COMMAND_QUEUE,
    DEFAULT_EXECUTION_COMMAND_ROUTING_KEY,
    DEFAULT_EXECUTION_EXCHANGE,
    DEFAULT_EXECUTION_RESULT_ROUTING_KEY,
    DEFAULT_NODE_CONCURRENCY,
    DEFAULT_OUTBOX_MAX_ENTRIES,
    DEFAULT_RECONNECT_DELAY_MS,
    DEFAULT_RECONNECT_MAX_DELAY_MS,
    ENV_KEYS,
} from '../../../constants/index.js'
import {buildAmqpUrl, isUrlDebug} from '../../amqp-url.js'
import {readInt, readString} from '../../env-reader.js'

const OUTBOX_DIRECTORY_NAME = 'atp-exec-node-outbox'

/**
 * 加载消息通信配置
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @param {string} nodeId 节点 ID，用于生成节点专属调试队列
 * @returns {{rabbitMq: object, debug: object}} 消息与调试配置
 */
export function loadMessagingConfig(env, nodeId) {
    return {
        rabbitMq: {
            url: buildAmqpUrl(env),
            urlDebug: isUrlDebug(env),
            exchange: readString(
                env,
                ENV_KEYS.EXECUTION_EXCHANGE,
                DEFAULT_EXECUTION_EXCHANGE,
            ),
            commandQueue: readString(
                env,
                ENV_KEYS.EXECUTION_COMMAND_QUEUE,
                DEFAULT_EXECUTION_COMMAND_QUEUE,
            ),
            commandRoutingKey: readString(
                env,
                ENV_KEYS.EXECUTION_COMMAND_ROUTING_KEY,
                DEFAULT_EXECUTION_COMMAND_ROUTING_KEY,
            ),
            resultRoutingKey: readString(
                env,
                ENV_KEYS.EXECUTION_RESULT_ROUTING_KEY,
                DEFAULT_EXECUTION_RESULT_ROUTING_KEY,
            ),
            reconnectDelayMs: readInt(
                env,
                ENV_KEYS.EXEC_RECONNECT_DELAY_MS,
                DEFAULT_RECONNECT_DELAY_MS,
            ),
            reconnectMaxDelayMs: readInt(
                env,
                ENV_KEYS.EXEC_RECONNECT_MAX_DELAY_MS,
                DEFAULT_RECONNECT_MAX_DELAY_MS,
            ),
            prefetch: readInt(
                env,
                ENV_KEYS.EXEC_NODE_CONCURRENCY,
                DEFAULT_NODE_CONCURRENCY,
            ),
            // 待发结果按节点落盘，进程被强杀后重启仍可重放
            outbox: {
                filePath: readString(
                    env,
                    ENV_KEYS.EXEC_OUTBOX_FILE,
                    path.join(
                        os.tmpdir(),
                        OUTBOX_DIRECTORY_NAME,
                        `outbox-${nodeId}.json`,
                    ),
                ),
                maxEntries: readInt(
                    env,
                    ENV_KEYS.EXEC_OUTBOX_MAX_ENTRIES,
                    DEFAULT_OUTBOX_MAX_ENTRIES,
                ),
            },
        },
        debug: {
            exchange: readString(
                env,
                ENV_KEYS.DEBUG_CONTROL_EXCHANGE,
                DEFAULT_DEBUG_EXCHANGE,
            ),
            executionQueue: readString(
                env,
                ENV_KEYS.EXEC_DEBUG_EXECUTION_QUEUE,
                `${DEBUG_EXECUTION_QUEUE_PREFIX}${nodeId}`,
            ),
            executionRoutingKey: readString(
                env,
                ENV_KEYS.EXEC_DEBUG_EXECUTION_ROUTING_KEY,
                `${DEBUG_EXECUTION_ROUTING_KEY_PREFIX}${nodeId}`,
            ),
            controlQueue: readString(
                env,
                ENV_KEYS.EXEC_DEBUG_CONTROL_QUEUE,
                `${DEBUG_CONTROL_QUEUE_PREFIX}${nodeId}`,
            ),
            controlRoutingKey: readString(
                env,
                ENV_KEYS.EXEC_DEBUG_CONTROL_ROUTING_KEY,
                `${DEBUG_CONTROL_ROUTING_KEY_PREFIX}${nodeId}`,
            ),
            gateTimeoutMs: readInt(
                env,
                ENV_KEYS.EXEC_DEBUG_GATE_TIMEOUT_MS,
                DEFAULT_DEBUG_GATE_TIMEOUT_MS,
            ),
        },
        // 任务取消指令按节点隔离，由节点自行声明队列
        cancel: {
            queue: readString(
                env,
                ENV_KEYS.EXEC_CANCEL_QUEUE,
                `${CANCEL_QUEUE_PREFIX}${nodeId}`,
            ),
            routingKey: readString(
                env,
                ENV_KEYS.EXEC_CANCEL_ROUTING_KEY,
                `${CANCEL_ROUTING_KEY_PREFIX}${nodeId}`,
            ),
        },
    }
}
