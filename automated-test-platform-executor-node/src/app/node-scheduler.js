/**
 * 执行节点统一调度入口
 * 把浏览器、消息、消费者、心跳等独立模块登记为统一生命周期，集中完成启动、停止入口、排空与资源收尾
 *
 * @Author ByDWL
 */

import {createModuleScheduler} from './module-scheduler.js'

/**
 * 创建节点调度器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object} params.browserManager 浏览器管理器
 * @param {object} params.broker RabbitMQ 客户端
 * @param {object} params.semaphore 并发信号量
 * @param {object} params.heartbeat 心跳上报器
 * @param {object} params.taskConsumer 任务执行消费者
 * @param {object} params.debugControlConsumer 调试控制消费者
 * @param {object} params.cancelConsumer 任务取消消费者
 * @returns {object} 节点调度器
 */
export function createNodeScheduler({
                                        config,
                                        log,
                                        browserManager,
                                        broker,
                                        semaphore,
                                        heartbeat,
                                        taskConsumer,
                                        debugControlConsumer,
                                        cancelConsumer,
                                    }) {
    const scheduler = createModuleScheduler({log})

    // 先注册启动入口模块，后注册收尾模块；停止时逆序执行保证心跳和消费先停止、浏览器先于连接关闭
    scheduler.register({
        name: 'browser-idle-reclaim',
        start: () => browserManager.startIdleReclaim?.(),
    })
    scheduler.register({
        name: 'messaging-broker',
        start: () => broker.connect(),
        stopFinalize: () => broker.close(),
    })
    scheduler.register({
        name: 'task-execution-consumer',
        start: () => broker.subscribe({
            queue: config.rabbitMq.commandQueue,
            label: '执行指令',
            handler: taskConsumer.handle,
        }),
        stopIntake: () => broker.unsubscribe(config.rabbitMq.commandQueue),
    })
    if (config.debug) {
        scheduler.register({
            name: 'debug-execution-consumer',
            start: () => broker.subscribe({
                queue: config.debug.executionQueue,
                label: '调试执行指令',
                handler: taskConsumer.handle,
            }),
            stopIntake: () => broker.unsubscribe(config.debug.executionQueue),
        })
        scheduler.register({
            name: 'debug-control-consumer',
            start: () => broker.subscribe({
                queue: config.debug.controlQueue,
                label: '调试控制指令',
                handler: debugControlConsumer.handle,
            }),
            stopIntake: () => broker.unsubscribe(config.debug.controlQueue),
        })
    }
    if (config.cancel) {
        scheduler.register({
            name: 'cancel-consumer',
            start: () => broker.subscribe({
                queue: config.cancel.queue,
                label: '任务取消指令',
                handler: cancelConsumer.handle,
            }),
            stopIntake: () => broker.unsubscribe(config.cancel.queue),
        })
    }
    scheduler.register({
        name: 'heartbeat',
        start: () => heartbeat.start(),
        stopIntake: () => heartbeat.stop(),
    })
    scheduler.register({
        name: 'browser-manager',
        stopFinalize: () => browserManager.closeAll(),
    })

    return {
        start: () => scheduler.startAll(),
        stopIntake: () => scheduler.stopIntakeAll(),
        drain: (timeoutMs) => semaphore.drain(timeoutMs),
        finalize: () => scheduler.finalizeAll(),
        modules: () => scheduler.list(),
    }
}
