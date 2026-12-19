/**
 * AMQP 连接地址构建
 * 优先使用完整地址，否则按主机、端口、账号和虚拟主机拼接
 *
 * @Author ByDWL
 */

import {
    DEFAULT_RABBITMQ_HOST,
    DEFAULT_RABBITMQ_PASSWORD,
    DEFAULT_RABBITMQ_PORT,
    DEFAULT_RABBITMQ_USER,
    DEFAULT_RABBITMQ_VHOST,
    ENV_KEYS,
    ROOT_VHOST_PATH,
} from '../constants/index.js'
import {readBool, readInt, readString} from './env-reader.js'

/**
 * 构建 AMQP 连接地址
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @returns {string} AMQP 地址
 */
export function buildAmqpUrl(env = process.env) {
    const explicit = readString(env, ENV_KEYS.RABBITMQ_URL, '')
    if (explicit) {
        return explicit
    }
    const host = readString(env, ENV_KEYS.RABBITMQ_HOST, DEFAULT_RABBITMQ_HOST)
    const port = readInt(env, ENV_KEYS.RABBITMQ_PORT, DEFAULT_RABBITMQ_PORT)
    const user = encodeURIComponent(
        readString(env, ENV_KEYS.RABBITMQ_USER, DEFAULT_RABBITMQ_USER),
    )
    const password = encodeURIComponent(
        readString(env, ENV_KEYS.RABBITMQ_PASSWORD, DEFAULT_RABBITMQ_PASSWORD),
    )
    const vhost = readString(
        env,
        ENV_KEYS.RABBITMQ_VHOST,
        DEFAULT_RABBITMQ_VHOST,
    )
    const vhostPath =
        vhost === DEFAULT_RABBITMQ_VHOST
            ? ROOT_VHOST_PATH
            : encodeURIComponent(vhost)
    return `amqp://${user}:${password}@${host}:${port}/${vhostPath}`
}

/**
 * 是否启用明文 AMQP 地址调试
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @returns {boolean} 是否启用
 */
export function isUrlDebug(env) {
    return readBool(env, ENV_KEYS.EXEC_DEBUG_AMQP_URL, false)
}
