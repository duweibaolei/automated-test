/**
 * 节点配置加载入口
 * 按配置域加载并汇总，保持原有配置树结构不变
 *
 * @Author ByDWL
 */

import {loadArtifactConfig} from './sections/execution/artifact-config.js'
import {loadBrowserConfig} from './sections/execution/browser-config.js'
import {loadLogConfig} from './sections/execution/log-config.js'
import {loadMessagingConfig} from './sections/runtime/messaging-config.js'
import {loadNodeConfig} from './sections/runtime/node-config.js'

/**
 * 加载节点配置
 *
 * @param {NodeJS.ProcessEnv} env 环境变量表
 * @returns {object} 节点配置
 */
export function loadConfig(env = process.env) {
    const node = loadNodeConfig(env)
    return {
        ...loadMessagingConfig(env, node.id),
        node,
        browser: loadBrowserConfig(env),
        ...loadArtifactConfig(env, node.id),
        log: loadLogConfig(env),
    }
}
