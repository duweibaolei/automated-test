/**
 * 执行指令分发
 * 按是否为调试指令调用普通执行器或调试执行器，并将结果与调试事件统一投递到结果发布器
 *
 * @Author ByDWL
 */

/**
 * 创建执行指令分发器
 *
 * @param {object} params 依赖
 * @param {object} params.runner 普通执行编排器
 * @param {object} params.debugRunner 调试执行器
 * @param {object} params.resultPublisher 结果发布器
 * @returns {object} 分发器
 */
export function createTaskDispatcher({runner, debugRunner, resultPublisher}) {
    /**
     * 执行一条指令并回传结果
     *
     * @param {object} params 分发参数
     * @param {object} params.message 执行指令
     * @param {boolean} params.isDebug 是否为调试指令
     * @returns {Promise<void>} 完成信号
     */
    async function dispatch({message, isDebug}) {
        if (isDebug) {
            await debugRunner.run(message, async (event) => {
                await resultPublisher.publish(event)
            })
            return
        }
        const {result} = await runner.run(message)
        await resultPublisher.publish(result)
    }

    return {dispatch}
}
