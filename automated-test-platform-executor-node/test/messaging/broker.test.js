/**
 * RabbitMQ 客户端测试
 * 验证连接失败时释放已建立的连接, 避免反复重连累积连接与消费者标签
 *
 * @Author ByDWL
 */

import test from 'node:test'
import assert from 'node:assert/strict'

import {createBroker} from '../../src/modules/messaging/broker.js'
import {loadConfig} from '../../src/config/index.js'

/**
 * 构建测试日志器
 *
 * @returns {object} 日志器
 */
function silentLogger() {
    return {
        debug() {
        }, info() {
        }, warn() {
        }, error() {
        }
    }
}

/**
 * 构建最小配置
 *
 * @param {object} [overrides] 覆盖项
 * @returns {object} 配置
 */
function buildConfig(overrides = {}) {
    // 节点上传令牌为必填项, 测试显式注入避免启动校验失败
    const config = loadConfig({EXEC_NODE_TOKEN: 'test-node-token'})
    config.rabbitMq.reconnectDelayMs = 60000
    config.rabbitMq.outbox = {filePath: null, maxEntries: 10}
    Object.assign(config.rabbitMq, overrides)
    return config
}

/**
 * 等待条件成立
 *
 * @param {Function} condition 条件
 * @param {number} [timeoutMs] 超时毫秒数
 * @returns {Promise<void>} 完成信号
 */
async function waitFor(condition, timeoutMs = 1000) {
    const deadline = Date.now() + timeoutMs
    while (Date.now() < deadline) {
        if (condition()) {
            return
        }
        await new Promise((resolve) => setTimeout(resolve, 5))
    }
    throw new Error('等待条件超时')
}

test('创建通道失败时关闭已建立的连接, 连接数与关闭数一致', async () => {
    let created = 0
    let closed = 0
    const amqpClient = {
        async connect() {
            created += 1
            return {
                on() {
                },
                async createChannel() {
                    throw new Error('通道创建失败')
                },
                async createConfirmChannel() {
                    throw new Error('确认通道创建失败')
                },
                async close() {
                    closed += 1
                },
            }
        },
    }
    const broker = createBroker({
        config: buildConfig(),
        log: silentLogger(),
        amqpClient,
    })

    await broker.connect()

    assert.equal(created, 1)
    assert.equal(closed, 1)
    await broker.close()
})

test('拓扑声明失败时同样释放连接', async () => {
    let closed = 0
    const amqpClient = {
        async connect() {
            return {
                on() {
                },
                async createChannel() {
                    return {
                        async prefetch() {
                        },
                        async assertExchange() {
                            throw new Error('PRECONDITION_FAILED')
                        },
                    }
                },
                async createConfirmChannel() {
                    return {}
                },
                async close() {
                    closed += 1
                },
            }
        },
    }
    const broker = createBroker({
        config: buildConfig(),
        log: silentLogger(),
        amqpClient,
    })

    await broker.connect()

    assert.equal(closed, 1)
    await broker.close()
})

test('连续连接失败不保留旧连接引用', async () => {
    let created = 0
    let closed = 0
    const amqpClient = {
        async connect() {
            created += 1
            return {
                on() {
                },
                async createChannel() {
                    throw new Error('通道创建失败')
                },
                async createConfirmChannel() {
                    throw new Error('确认通道创建失败')
                },
                async close() {
                    closed += 1
                },
            }
        },
    }
    const broker = createBroker({
        config: buildConfig(),
        log: silentLogger(),
        amqpClient,
    })

    for (let index = 0; index < 5; index += 1) {
        await broker.connect()
    }

    assert.equal(created, 5)
    assert.equal(closed, 5)
    await broker.close()
})

test('publish 失败进入待发队列后重连: 先补发结果再恢复消费且队列归零', async () => {
    const events = []
    const published = []
    let created = 0

    /**
     * 构建连接级通道替身
     *
     * @param {string} label 连接标识
     * @param {boolean} failPublish 是否让发布确认失败
     * @returns {{consumeChannel: object, publishChannel: object}} 通道替身
     */
    function buildChannels(label, failPublish) {
        return {
            consumeChannel: {
                async prefetch() {
                },
                async assertExchange() {
                },
                async assertQueue() {
                },
                async bindQueue() {
                },
                async consume() {
                    events.push(`consume:${label}`)
                    return {consumerTag: `tag-${label}`}
                },
                async close() {
                },
            },
            publishChannel: {
                publish(exchange, routingKey, body, options, callback) {
                    events.push(`publish:${label}`)
                    if (failPublish) {
                        setImmediate(() => callback(new Error('发布确认失败')))
                        return true
                    }
                    published.push(JSON.parse(body.toString('utf8')))
                    setImmediate(() => callback(null))
                    return true
                },
                async close() {
                },
            },
        }
    }

    const amqpClient = {
        async connect() {
            created += 1
            const channels = buildChannels(
                created === 1 ? 'first' : 'second',
                created === 1,
            )
            const listeners = new Map()
            const connection = {
                listeners,
                on(event, handler) {
                    listeners.set(event, handler)
                    return connection
                },
                async createChannel() {
                    return channels.consumeChannel
                },
                async createConfirmChannel() {
                    return channels.publishChannel
                },
                async close() {
                },
            }
            if (created === 1) {
                amqpClient.firstConnection = connection
            }
            return connection
        },
    }
    const config = buildConfig({
        reconnectDelayMs: 5,
        reconnectMaxDelayMs: 10,
    })
    config.debug = null
    config.cancel = null
    const broker = createBroker({
        config,
        log: silentLogger(),
        amqpClient,
    })
    await broker.subscribe({
        queue: config.rabbitMq.commandQueue,
        label: '测试指令',
        handler: async () => {
        },
    })
    await broker.connect()

    let publishError = null
    try {
        await broker.publish(config.rabbitMq.resultRoutingKey, {
            executionId: 880004,
            status: 'passed',
        })
    } catch (error) {
        publishError = error
    }
    assert.equal(publishError?.resultQueued, true)
    assert.equal(broker.pendingOutbox, 1)

    // 模拟 broker 断开触发自动重连
    amqpClient.firstConnection.listeners.get('close')()
    await waitFor(
        () =>
            created === 2 &&
            events.includes('consume:second') &&
            broker.pendingOutbox === 0,
    )

    assert.equal(published.length, 1)
    assert.equal(published[0].executionId, 880004)
    assert.ok(
        events.indexOf('publish:second') < events.indexOf('consume:second'),
    )
    await broker.close()
})
