/**
 * 单步调试执行编排
 * 每步完成后回传截图并等待控制指令，只产生调试事件，不写正式任务执行记录
 *
 * @Author ByDWL
 */

import {
    DEBUG_COMMAND,
    DEBUG_EVENT,
    DEBUG_RUN_STATUS,
    DEFAULT_DEBUG_GATE_TIMEOUT_MS,
    EXECUTION_STATUS,
    TEXT_LIMIT,
} from '../../../constants/index.js'
import {toErrorReason} from '../../../shared/error-message.js'
import {capturePageScreenshot} from '../../browser/screenshot.js'
import {precheck} from '../context/validation/precheck.js'
import {maskStepResult} from '../context/variables/secret-masker.js'
import {buildDebugEvent} from '../result/result-builder.js'
import {createSessionStepExecutor} from '../step/executor/step-executor.js'
import {createDebugGate} from './debug-gate.js'

/**
 * 安全关闭浏览器会话，关闭失败不影响调试事件
 *
 * @param {object|null} session 会话
 */
async function safeClose(session) {
    if (!session) {
        return
    }
    try {
        await session.close()
    } catch {
        // 调试结果已生成，忽略会话关闭异常
    }
}

/**
 * 创建调试执行器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object} params.browserManager 浏览器管理器
 * @param {object|null} [params.debugGates] 调试闸门注册表
 * @returns {object} 调试执行器
 */
export function createDebugRunner({
                                      config,
                                      log,
                                      browserManager,
                                      debugGates = null,
                                  }) {
    const gateTimeoutMs =
        config.debug?.gateTimeoutMs ?? DEFAULT_DEBUG_GATE_TIMEOUT_MS

    /**
     * 执行一条调试指令
     *
     * @param {object} message 调试执行指令
     * @param {Function} onEvent 调试事件回调
     * @returns {Promise<{status: string}>} 调试结果摘要
     */
    async function run(message, onEvent) {
        const startedAt = Date.now()
        const executionId = message?.executionId ?? null
        const debugSessionId = message?.debugSessionId ?? null
        const fields = {
            executionId,
            debugSessionId,
            taskId: message?.taskId ?? null,
            caseNo: message?.caseNo ?? null,
        }

        const emit = async (event) => {
            try {
                await onEvent(event)
            } catch (error) {
                log.warn('调试事件回传失败，已进入待发队列或发布状态待确认', {
                    ...fields,
                    debugEvent: event?.debugEvent ?? null,
                    reason:
                        toErrorReason(error),
                })
            }
        }

        // 绑定当前执行与调试会话，调用点只需声明事件类型与差异字段
        const emitEvent = (debugEvent, extra = {}) =>
            emit(
                buildDebugEvent({
                    executionId,
                    debugSessionId,
                    debugEvent,
                    ...extra,
                }),
            )

        const checked = precheck(message, {
            maxSchemaVersion: config.node.maxSchemaVersion,
        })
        if (checked.status === EXECUTION_STATUS.ERROR) {
            log.warn('调试指令预检失败', {
                ...fields,
                errorCode: checked.errorCode,
                errorMessage: checked.errorMessage,
            })
            await emitEvent(DEBUG_EVENT.FAILED, {
                errorMessage: `[${checked.errorCode}] ${checked.errorMessage}`,
            })
            return {status: DEBUG_RUN_STATUS.FAILED}
        }

        const steps = checked.resolvedSteps
        if (steps.length === 0) {
            await emitEvent(DEBUG_EVENT.COMPLETED)
            return {status: DEBUG_RUN_STATUS.COMPLETED}
        }

        const {values, secretKeys} = checked.variables
        const gate = debugGates
            ? debugGates.register(debugSessionId)
            : createDebugGate({timeoutMs: gateTimeoutMs})

        log.info('开始逐步调试', {
            ...fields,
            caseName: message?.caseName ?? null,
            browserType: message?.browserType ?? config.browser.type,
            stepCount: steps.length,
            gateTimeoutMs,
        })

        let session = null
        try {
            session = await browserManager.openSession({
                browserType: message?.browserType || config.browser.type,
            })
            const executor = createSessionStepExecutor({
                page: session.page,
                config,
                log,
                loginConfig: message?.loginConfig ?? null,
                baseUrl: checked.contexts.baseUrl,
            })

            let index = 0
            let continueMode = false
            while (index < steps.length) {
                const step = steps[index]
                const stepResult = await executor.runStep(step)
                // 调试只脱敏错误信息，实际值保持原样供用户查看
                maskStepResult(stepResult, values, secretKeys, {
                    includeActualValue: false,
                })
                const screenshot = await capturePageScreenshot({
                    page: session.page,
                    log,
                    fields,
                    failureMessage: '调试截图失败',
                    asBase64: true,
                })

                // 任一步骤失败即终止调试，并保留错误信息
                if (stepResult.errorMessage) {
                    log.warn('调试步骤失败，终止调试', {
                        ...fields,
                        stepOrder: stepResult.stepOrder,
                        actionType: stepResult.actionType,
                        errorMessage: stepResult.errorMessage,
                    })
                    await emitEvent(DEBUG_EVENT.FAILED, {
                        stepOrder: stepResult.stepOrder,
                        screenshot,
                        errorMessage: stepResult.errorMessage,
                    })
                    return {status: DEBUG_RUN_STATUS.FAILED}
                }

                if (continueMode) {
                    index += 1
                    continue
                }

                await emitEvent(DEBUG_EVENT.STEP, {
                    stepOrder: stepResult.stepOrder,
                    screenshot,
                })

                let command
                try {
                    command = await gate.waitForCommand(gateTimeoutMs)
                } catch {
                    log.warn('调试等待控制指令超时', {
                        ...fields,
                        stepOrder: stepResult.stepOrder,
                    })
                    await emitEvent(DEBUG_EVENT.EXPIRED, {
                        stepOrder: stepResult.stepOrder,
                    })
                    return {status: DEBUG_RUN_STATUS.EXPIRED}
                }

                if (command === DEBUG_COMMAND.STOP) {
                    log.info('调试被用户停止', {
                        ...fields,
                        stepOrder: stepResult.stepOrder,
                    })
                    await emitEvent(DEBUG_EVENT.STOPPED, {
                        stepOrder: stepResult.stepOrder,
                    })
                    return {status: DEBUG_RUN_STATUS.STOPPED}
                }
                if (command === DEBUG_COMMAND.CONTINUE) {
                    continueMode = true
                }
                index += 1
            }

            const lastStep = steps[steps.length - 1]
            await emitEvent(DEBUG_EVENT.COMPLETED, {
                stepOrder: lastStep?.stepOrder ?? null,
            })
            log.info('逐步调试完成', {
                ...fields,
                durationMs: Date.now() - startedAt,
            })
            return {status: DEBUG_RUN_STATUS.COMPLETED}
        } catch (error) {
            const reason = toErrorReason(error)
            log.error('调试过程异常', {...fields, reason})
            await emitEvent(DEBUG_EVENT.FAILED, {
                errorMessage: `调试异常：${reason}`.slice(
                    0,
                    TEXT_LIMIT.ERROR_MESSAGE,
                ),
            })
            return {status: DEBUG_RUN_STATUS.FAILED}
        } finally {
            await safeClose(session)
            if (debugGates) {
                debugGates.release(debugSessionId)
            }
        }
    }

    return {run}
}
