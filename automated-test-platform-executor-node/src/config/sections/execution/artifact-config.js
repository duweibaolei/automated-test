/**
 * 执行产物配置
 * 加载截图、录像和产物上传参数
 *
 * @Author ByDWL
 */

import os from 'node:os'
import path from 'node:path'

import {
    DEFAULT_ARTIFACT_BASE_URL,
    DEFAULT_ARTIFACT_ENABLED,
    DEFAULT_ARTIFACT_TIMEOUT_MS,
    DEFAULT_SCREENSHOT_ENABLED,
    DEFAULT_VIDEO_ENABLED,
    ENV_KEYS,
} from '../../../constants/index.js'
import {readBool, readInt, readString} from '../../env-reader.js'

const DEFAULT_VIDEO_DIRECTORY_NAME = 'atp-exec-videos'

/**
 * 历史公开的节点上传令牌默认值，仅用于拒绝该取值
 */
const LEGACY_PUBLIC_NODE_TOKEN = 'atp-exec-node-dev'

/**
 * 读取必填的节点上传令牌
 * <p>
 * 令牌缺失、为空白或沿用历史公开默认值时直接抛错，让节点启动失败，
 * 避免产物上传以公开令牌运行。
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @returns {string} 节点上传令牌
 */
function readNodeToken(env) {
    const token = readString(env, ENV_KEYS.EXEC_NODE_TOKEN, '')
    if (token === LEGACY_PUBLIC_NODE_TOKEN) {
        throw new Error(
            `执行节点上传令牌不得使用公开默认值 ${LEGACY_PUBLIC_NODE_TOKEN}，请注入 ${ENV_KEYS.EXEC_NODE_TOKEN}`,
        )
    }
    if (token.trim() === '') {
        throw new Error(`缺少必填环境变量 ${ENV_KEYS.EXEC_NODE_TOKEN}：执行节点上传令牌未配置`)
    }
    return token
}

/**
 * 加载执行产物配置
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @param {string} [nodeId] 节点 ID，用于隔离录像目录
 * @returns {{screenshot: object, video: object, artifact: object}} 产物配置
 */
export function loadArtifactConfig(env, nodeId = 'node') {
    return {
        screenshot: {
            enabled: readBool(
                env,
                ENV_KEYS.EXEC_SCREENSHOT_ENABLED,
                DEFAULT_SCREENSHOT_ENABLED,
            ),
        },
        video: {
            enabled: readBool(
                env,
                ENV_KEYS.EXEC_VIDEO_ENABLED,
                DEFAULT_VIDEO_ENABLED,
            ),
            dir: readString(
                env,
                ENV_KEYS.EXEC_VIDEO_DIR,
                path.join(
                    os.tmpdir(),
                    DEFAULT_VIDEO_DIRECTORY_NAME,
                    String(nodeId),
                ),
            ),
        },
        artifact: {
            enabled: readBool(
                env,
                ENV_KEYS.EXEC_ARTIFACT_ENABLED,
                DEFAULT_ARTIFACT_ENABLED,
            ),
            baseUrl: readString(
                env,
                ENV_KEYS.EXEC_ARTIFACT_BASE_URL,
                DEFAULT_ARTIFACT_BASE_URL,
            ),
            nodeToken: readNodeToken(env),
            timeoutMs: readInt(
                env,
                ENV_KEYS.EXEC_ARTIFACT_TIMEOUT_MS,
                DEFAULT_ARTIFACT_TIMEOUT_MS,
            ),
        },
    }
}
