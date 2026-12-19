/**
 * RabbitMQ 拓扑声明
 * 维护共享指令队列与节点调试队列的交换机、队列及绑定关系
 *
 * @Author ByDWL
 */

import {COMMAND_QUEUE_ARGUMENTS, DEAD_LETTER_QUEUE_ARGUMENTS, EXCHANGE_TYPE,} from '../../constants/index.js'

/**
 * 声明交换机与指令队列
 *
 * 指令队列参数必须与 Java 侧 RabbitMqConfig#executionTaskExecuteQueue 逐项一致，
 * 否则先声明的一方决定终态，另一端启动时报 PRECONDITION_FAILED（406）
 *
 * @param {object} channel RabbitMQ 通道
 * @param {object} config 节点配置
 * @returns {Promise<void>} 完成信号
 */
export async function assertTopology(channel, config) {
    await channel.assertExchange(config.rabbitMq.exchange, EXCHANGE_TYPE, {
        durable: true,
    })
    await channel.assertQueue(config.rabbitMq.commandQueue, {
        durable: true,
        arguments: {...COMMAND_QUEUE_ARGUMENTS},
    })
    await channel.bindQueue(
        config.rabbitMq.commandQueue,
        config.rabbitMq.exchange,
        config.rabbitMq.commandRoutingKey,
    )

    // 节点专属执行队列与调试控制队列均由节点声明，与共享指令队列隔离
    const debug = config.debug
    if (debug) {
        await channel.assertExchange(debug.exchange, EXCHANGE_TYPE, {
            durable: true,
        })
        await channel.assertQueue(debug.executionQueue, {
            durable: true,
            arguments: {...DEAD_LETTER_QUEUE_ARGUMENTS},
        })
        await channel.bindQueue(
            debug.executionQueue,
            config.rabbitMq.exchange,
            debug.executionRoutingKey,
        )
        await channel.assertQueue(debug.controlQueue, {
            durable: true,
            arguments: {...DEAD_LETTER_QUEUE_ARGUMENTS},
        })
        await channel.bindQueue(
            debug.controlQueue,
            debug.exchange,
            debug.controlRoutingKey,
        )
    }

    // 取消指令按节点路由键投递，队列参数与调试队列共用同一死信口径
    if (config.cancel) {
        await channel.assertQueue(config.cancel.queue, {
            durable: true,
            arguments: {...DEAD_LETTER_QUEUE_ARGUMENTS},
        })
        await channel.bindQueue(
            config.cancel.queue,
            config.rabbitMq.exchange,
            config.cancel.routingKey,
        )
    }
}
