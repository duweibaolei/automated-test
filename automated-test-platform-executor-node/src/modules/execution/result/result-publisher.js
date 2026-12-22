/**
 * 执行结果发布器
 * 按配置的结果路由键投递执行结果与调试事件，供业务消费者按端口依赖
 *
 * @Author ByDWL
 */

/**
 * 创建结果发布器
 *
 * @param {object} params 依赖
 * @param {string} params.routingKey 结果路由键
 * @param {Function} params.publish 消息发布函数
 * @returns {object} 发布器
 */
export function createResultPublisher({routingKey, publish}) {
    /**
     * 发布一条结果消息或调试事件
     *
     * @param {object} payload 消息负载
     * @returns {Promise<void>} 完成信号
     */
    async function publishResult(payload) {
        await publish(routingKey, payload)
    }

    return {publish: publishResult}
}
