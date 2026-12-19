/**
 * 步骤执行循环
 * 按顺序执行步骤并在每步结束后回传日志；收到取消时在步骤间停止后续步骤
 *
 * @Author ByDWL
 */

/**
 * 执行全部步骤
 *
 * @param {object} params 依赖
 * @param {object} params.executor 步骤执行器
 * @param {object[]} params.steps 已解析步骤
 * @param {Function} params.runStep 单步执行回调
 * @param {object} params.executionLogger 执行日志发布器
 * @param {object} params.fields 日志字段
 * @param {object} params.log 日志器
 * @param {object|null} [params.cancellation] 取消跟踪句柄
 * @param {number|null} [params.deadline] 执行截止时间戳，到达后停止后续步骤
 * @returns {Promise<object[]>} 步骤结果
 */
export async function executeSteps({
                                       executor,
                                       steps,
                                       runStep,
                                       executionLogger,
                                       fields,
                                       log,
                                       cancellation = null,
                                       deadline = null,
                                   }) {
    const stepResults = []
    for (const step of steps) {
        if (cancellation?.isCancelled()) {
            break
        }
        if (deadline !== null && Date.now() >= deadline) {
            break
        }
        const stepResult = await runStep(executor, step)
        stepResults.push(stepResult)
        if (stepResult.errorMessage && !cancellation?.isCancelled()) {
            log.warn('步骤执行失败', {
                executionId: fields.executionId,
                stepOrder: stepResult.stepOrder,
                actionType: stepResult.actionType,
                errorMessage: stepResult.errorMessage,
            })
        }
        await executionLogger.stepFinished(fields, stepResult)
    }
    return stepResults
}
