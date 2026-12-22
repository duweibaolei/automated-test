/**
 * 执行过程日志编排
 * 将开始、步骤完成/失败和执行结论统一发布到 MQ，发布失败由发布器忽略
 *
 * @Author ByDWL
 */

import {LOG_LEVEL} from '../../../../constants/index.js'
import {toErrorText} from '../../../../shared/error-message.js'

/**
 * 创建执行日志器
 *
 * @param {object} params 依赖
 * @param {object} params.log 本地日志器
 * @param {object|null} params.logPublisher MQ 日志发布器
 * @returns {object} 执行日志器
 */
export function createExecutionLogger({log, logPublisher = null}) {
    /**
     * 发布一条执行日志，异常只告警
     *
     * @param {object} fields 执行基础字段
     * @param {string} level 日志级别
     * @param {string} message 日志正文
     * @param {object} [extra] 附加字段
     */
    async function publish(fields, level, message, extra = {}) {
        if (!logPublisher) {
            return
        }
        try {
            await logPublisher.publish({
                executionId: fields.executionId,
                taskId: fields.taskId,
                caseNo: fields.caseNo,
                level,
                message,
                ...extra,
            })
        } catch (error) {
            log.warn('执行日志发布异常，已忽略', {
                executionId: fields.executionId,
                reason: toErrorText(error),
            })
        }
    }

    /**
     * 记录步骤结果
     *
     * @param {object} fields 执行基础字段
     * @param {object} stepResult 步骤结果
     */
    async function stepFinished(fields, stepResult) {
        const extra = {stepOrder: stepResult.stepOrder}
        if (stepResult.errorMessage) {
            await publish(
                fields,
                LOG_LEVEL.WARN,
                `步骤 ${stepResult.stepOrder} 失败：${stepResult.errorMessage}`,
                extra,
            )
            return
        }
        await publish(
            fields,
            LOG_LEVEL.INFO,
            `步骤 ${stepResult.stepOrder} 完成`,
            extra,
        )
    }

    return {publish, stepFinished}
}
