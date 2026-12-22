/**
 * 执行前置准备
 * 统一完成指令预检、变量上下文提取与开始执行日志，供执行编排器直接消费
 *
 * @Author ByDWL
 */

import {EXECUTION_STATUS, LOG_LEVEL, TEXT_LIMIT,} from '../../../../constants/index.js'
import {precheck} from '../../context/validation/precheck.js'

/**
 * 准备一次普通执行
 *
 * @param {object} params 依赖与上下文
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object} params.executionLogger 执行日志发布器
 * @param {object} params.message 执行指令
 * @param {number|null} params.executionId 执行记录 ID
 * @param {object} params.fields 结构化日志字段
 * @returns {Promise<object>} 准备结果，failed=true 表示预检失败
 */
export async function prepareExecution({
                                           config,
                                           log,
                                           executionLogger,
                                           message,
                                           executionId,
                                           fields,
                                       }) {
    const checked = precheck(message, {
        maxSchemaVersion: config.node.maxSchemaVersion,
    })
    if (checked.status === EXECUTION_STATUS.ERROR) {
        log.warn('执行指令预检失败', {
            ...fields,
            errorCode: checked.errorCode,
            errorMessage: checked.errorMessage,
        })
        await executionLogger.publish(
            fields,
            LOG_LEVEL.ERROR,
            `指令预检失败 [${checked.errorCode}] ${checked.errorMessage}`,
        )
        return {failed: true, checked}
    }

    const {values, secretKeys} = checked.variables
    log.info('开始执行用例', {
        ...fields,
        caseName: message?.caseName ?? null,
        browserType: message?.browserType ?? config.browser.type,
        stepCount: checked.resolvedSteps.length,
        schemaVersion: checked.contexts.schemaVersion,
        envCode: message?.envCode ?? null,
    })
    await executionLogger.publish(
        fields,
        LOG_LEVEL.INFO,
        `开始执行用例，共 ${checked.resolvedSteps.length} 步`,
    )

    // 前置条件仅作为上下文文本，不作为已执行步骤
    if (checked.contexts.preCondition) {
        log.info('前置条件(仅记录，不执行)', {
            executionId,
            preCondition: String(checked.contexts.preCondition).slice(
                0,
                TEXT_LIMIT.PRE_CONDITION,
            ),
        })
    }
    for (const warning of checked.contexts.contextWarnings) {
        log.warn('上下文告警', {executionId, warning})
    }
    return {failed: false, checked, values, secretKeys}
}
