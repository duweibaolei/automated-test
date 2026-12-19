/**
 * 节点注册与心跳
 * 周期上报节点并发、浏览器与运行态快照，供平台观测节点状态
 *
 * @Author ByDWL
 */

import {HEARTBEAT_EVENT} from '../../constants/index.js'

/**
 * 创建心跳上报器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {Function} params.publish 发布函数
 * @param {Function} [params.snapshot] 运行态快照
 * @returns {object} 心跳上报器
 */
export function createHeartbeat({config, log, publish, snapshot}) {
    let timer = null
    // 断线期间心跳直接丢弃并累计，避免过期心跳进入待发队列
    let dropped = 0

    /**
     * 构造心跳负载
     *
     * @param {string} event 事件名
     * @returns {object} 心跳负载
     */
    function payload(event) {
        return {
            event,
            nodeId: config.node.id,
            concurrency: config.node.concurrency,
            schemaVersion: config.node.maxSchemaVersion,
            browserType: config.browser.type,
            timestamp: new Date().toISOString(),
            ...(snapshot ? snapshot() : {}),
        }
    }

    /**
     * 上报一次心跳
     *
     * @param {string} event 事件名
     * @returns {Promise<void>} 完成信号
     */
    async function report(event) {
        try {
            await publish(config.node.heartbeatRoutingKey, payload(event))
            log.debug('心跳已上报', {event, nodeId: config.node.id})
        } catch (error) {
            dropped += 1
            log.warn('心跳上报失败，已丢弃不补发', {
                event,
                nodeId: config.node.id,
                dropped,
                reason: String(error),
            })
        }
    }

    /**
     * 启动注册与周期心跳
     *
     * @returns {Promise<void>} 完成信号
     */
    async function start() {
        await report(HEARTBEAT_EVENT.REGISTERED)
        timer = setInterval(() => {
            report(HEARTBEAT_EVENT.HEARTBEAT).catch(() => {
            })
        }, config.node.heartbeatIntervalMs)
        timer.unref?.()
        log.info('节点已注册', {
            nodeId: config.node.id,
            concurrency: config.node.concurrency,
            browserType: config.browser.type,
        })
    }

    /**
     * 停止心跳
     */
    function stop() {
        if (timer) {
            clearInterval(timer)
            timer = null
        }
    }

    return {
        start,
        stop,
        report,
        get dropped() {
            return dropped
        },
    }
}
