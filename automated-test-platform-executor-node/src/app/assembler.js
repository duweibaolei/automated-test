/**
 * 执行节点依赖组装器
 * 统一创建基础设施、业务执行器、消息消费者与调度器，入口与脚本只从此处获取组件
 *
 * @Author ByDWL
 */

import {loadConfig} from '../config/index.js'
import {createLogger} from '../shared/logger.js'
import {createBrowserManager} from '../modules/browser/browser-manager.js'
import {createCancelConsumer} from '../modules/execution/cancel/cancel-consumer.js'
import {createExecutionCancellations} from '../modules/execution/cancel/execution-cancellations.js'
import {createTaskExecutionConsumer} from '../modules/execution/consumer/task-consumer.js'
import {createDebugControlConsumer} from '../modules/execution/debug/debug-control-consumer.js'
import {createDebugGateRegistry} from '../modules/execution/debug/debug-gate-registry.js'
import {createDebugRunner} from '../modules/execution/debug/debug-runner.js'
import {createExecutionDedupeRegistry} from '../modules/execution/dedupe/execution-dedupe-registry.js'
import {createExecutionRunner} from '../modules/execution/execute/execution-runner.js'
import {createArtifactUploader} from '../modules/execution/result/artifact-uploader.js'
import {createLogPublisher} from '../modules/execution/result/log-publisher.js'
import {createResultPublisher} from '../modules/execution/result/result-publisher.js'
import {createBroker} from '../modules/messaging/broker.js'
import {createHeartbeat} from '../modules/node/heartbeat.js'
import {createSemaphore} from '../modules/node/semaphore.js'
import {createShutdownController} from '../modules/node/shutdown.js'
import {createNodeScheduler} from './node-scheduler.js'

/**
 * 创建节点全部组件，但不建立网络连接或启动定时器
 * 脚本可传入覆盖后的配置复用同一套组装关系
 *
 * @param {object} [options] 组装选项
 * @param {NodeJS.ProcessEnv} [options.env] 环境变量表
 * @param {object} [options.config] 已加载或覆盖的配置
 * @param {object} [options.log] 日志器
 * @param {object|null} [options.browserManager] 可选浏览器管理器，供链路测试注入页面替身
 * @returns {object} 节点组件
 */
export function createNodeComponents({
                                         env = process.env,
                                         config = loadConfig(env),
                                         log = createLogger('executor-node', config.log.level, {
                                             target: config.log.target,
                                             filePath: config.log.filePath,
                                             maxBytes: config.log.maxBytes,
                                         }),
                                         browserManager: providedBrowserManager = null,
                                     } = {}) {
    const browserManager =
        providedBrowserManager ??
        createBrowserManager({
            headless: config.browser.headless,
            idleTimeoutMs: config.browser.idleTimeoutMs,
            ignoreHttpsErrors: config.browser.ignoreHttpsErrors,
            videoPathTimeoutMs: config.browser.videoPathTimeoutMs,
            log,
        })
    const debugGates = createDebugGateRegistry({
        timeoutMs: config.debug?.gateTimeoutMs,
    })
    const broker = createBroker({config, log})
    const artifactUploader = createArtifactUploader({config, log})
    const logPublisher = createLogPublisher({
        config,
        log,
        publishTransient: (routingKey, payload) =>
            broker.publishTransient(routingKey, payload),
    })
    const resultPublisher = createResultPublisher({
        routingKey: config.rabbitMq.resultRoutingKey,
        publish: (routingKey, payload) => broker.publish(routingKey, payload),
    })
    const cancellations = createExecutionCancellations({log})
    const runner = createExecutionRunner({
        config,
        log,
        browserManager,
        artifactUploader,
        logPublisher,
        cancellations,
    })
    const debugRunner = createDebugRunner({
        config,
        log,
        browserManager,
        debugGates,
    })
    const semaphore = createSemaphore(config.node.concurrency)
    const dedupe = createExecutionDedupeRegistry()
    const consumer = createTaskExecutionConsumer({
        config,
        log,
        resultPublisher,
        runner,
        debugRunner,
        semaphore,
        dedupe,
    })
    const controlConsumer = createDebugControlConsumer({log, debugGates})
    const cancelConsumer = createCancelConsumer({log, cancellations})
    const heartbeat = createHeartbeat({
        config,
        log,
        // 心跳只在实时链路有意义：断线时直接丢弃，不进入结果待发队列
        publish: (routingKey, payload) =>
            broker.publishTransient(routingKey, payload),
        snapshot: () => ({
            inFlight: semaphore.inFlight,
            browsers: browserManager.snapshot().browsers,
            // 平台据此区分节点崩溃与消息未投递
            errorCount: log.errorCount ?? 0,
        }),
    })
    const scheduler = createNodeScheduler({
        config,
        log,
        browserManager,
        broker,
        semaphore,
        heartbeat,
        taskConsumer: consumer,
        debugControlConsumer: controlConsumer,
        cancelConsumer,
    })
    const shutdown = createShutdownController({
        config,
        log,
        runtime: scheduler,
    })

    return {
        config,
        log,
        browserManager,
        debugGates,
        broker,
        artifactUploader,
        logPublisher,
        resultPublisher,
        runner,
        debugRunner,
        semaphore,
        consumer,
        controlConsumer,
        cancelConsumer,
        heartbeat,
        scheduler,
        shutdown,
    }
}

/**
 * 创建并启动节点
 *
 * @param {object} [options] 组装选项
 * @returns {Promise<object>} 已启动的节点组件
 */
export async function startNode(options = {}) {
    const components = createNodeComponents(options)
    const {config, log, scheduler} = components

    log.info('执行节点启动', {
        nodeId: config.node.id,
        concurrency: config.node.concurrency,
        maxSchemaVersion: config.node.maxSchemaVersion,
        browserType: config.browser.type,
        headless: config.browser.headless,
        exchange: config.rabbitMq.exchange,
        commandQueue: config.rabbitMq.commandQueue,
        debugExchange: config.debug?.exchange ?? null,
        debugExecutionQueue: config.debug?.executionQueue ?? null,
        debugControlQueue: config.debug?.controlQueue ?? null,
        ...(config.rabbitMq.urlDebug ? {amqpUrl: config.rabbitMq.url} : {}),
        cancelQueue: config.cancel?.queue ?? null,
    })

    await scheduler.start()
    return components
}
