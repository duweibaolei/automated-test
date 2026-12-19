/**
 * 普通用例执行编排
 * 依次完成预检、浏览器会话、逐步骤执行、产物收尾和结果汇总，异常也必须生成结果
 *
 * @Author ByDWL
 */

import path from 'node:path'

import {EXECUTION_ERROR_PREFIX, EXECUTION_STATUS, LOG_LEVEL, TEXT_LIMIT,} from '../../../constants/index.js'
import {formatLocalDateTime} from '../../../shared/date-time.js'
import {toErrorReason} from '../../../shared/error-message.js'
import {precheck} from '../context/precheck.js'
import {maskSecrets, maskStepResult} from '../context/secret-masker.js'
import {buildCancelledResult, buildFailureResult, buildResultMessage} from '../result/result-builder.js'
import {createSessionStepExecutor} from '../step/step-executor.js'
import {createExecutionArtifacts} from './execution-artifacts.js'
import {createExecutionLogger} from './execution-logger.js'
import {executeSteps} from './step-loop.js'

/**
 * 创建普通执行编排器
 *
 * @param {object} params 依赖
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object} params.browserManager 浏览器管理器
 * @param {object|null} [params.artifactUploader] 产物上传器
 * @param {object|null} [params.logPublisher] 执行日志发布器
 * @param {object|null} [params.cancellations] 执行取消登记表
 * @returns {object} 执行编排器
 */
export function createExecutionRunner({
                                          config,
                                          log,
                                          browserManager,
                                          artifactUploader = null,
                                          logPublisher = null,
                                          cancellations = null,
                                      }) {
    const executionLogger = createExecutionLogger({log, logPublisher})
    const artifacts = createExecutionArtifacts({
        config,
        log,
        artifactUploader,
    })

    /**
     * 执行单个步骤并脱敏错误与实际值
     *
     * @param {object} executor 步骤执行器
     * @param {object} step 步骤
     * @param {Map<string, unknown>} values 变量表
     * @param {Set<string>} secretKeys 敏感键
     * @returns {Promise<object>} 步骤结果
     */
    async function runStep(executor, step, values, secretKeys) {
        const stepResult = await executor.runStep(step)
        return maskStepResult(stepResult, values, secretKeys, {
            includeActualValue: true,
        })
    }

    /**
     * 构建预检失败结果
     *
     * @param {Date} startedAt 开始时间
     * @param {number|null} executionId 执行记录 ID
     * @param {object} checked 预检结果
     * @returns {object} 结果消息
     */
    function buildPrecheckErrorResult(startedAt, executionId, checked) {
        return buildFailureResult({
            executionId,
            startedAt,
            errorMessage: `[${checked.errorCode}] ${checked.errorMessage}`,
        })
    }

    /**
     * 执行单条指令消息
     *
     * @param {object} message 执行指令消息
     * @returns {Promise<{result: object, precheck: object}>} 执行结果
     */
    async function run(message) {
        const startedAt = new Date()
        const executionId = message?.executionId ?? null
        const cancellation = cancellations?.track(executionId) ?? null
        const fields = {
            executionId,
            taskId: message?.taskId ?? null,
            caseNo: message?.caseNo ?? null,
            retryIndex: message?.retryIndex ?? null,
        }

        if (cancellation?.isCancelled()) {
            log.info('执行开始前已收到取消，直接回传取消结果', fields)
            cancellation.release()
            return {
                precheck: null,
                result: buildCancelledResult({executionId, startedAt}),
            }
        }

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
            return {
                precheck: checked,
                result: buildPrecheckErrorResult(
                    startedAt,
                    executionId,
                    checked,
                ),
            }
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

        let session = null
        let unsubscribeCancel = null
        let stepResults = []
        let timeoutTimer = null
        let timedOut = false
        const executionTimeoutMs = config.node?.executionTimeoutMs ?? 0
        const deadline =
            executionTimeoutMs > 0
                ? startedAt.getTime() + executionTimeoutMs
                : null
        try {
            session = await browserManager.openSession({
                browserType: message?.browserType || config.browser.type,
                recordVideo: config.video?.enabled === true,
                // 录像目录按执行隔离，上传成功后由上传器删除本地文件
                videoDir: config.video?.dir
                    ? path.join(config.video.dir, String(executionId))
                    : null,
            })
            // 取消时直接关闭会话以中断正在执行的步骤，后续按取消结果收尾
            if (cancellation) {
                unsubscribeCancel = cancellation.subscribe(() => {
                    session?.close().catch((error) => {
                        log.warn('取消时关闭浏览器会话失败', {
                            executionId,
                            reason: toErrorReason(error),
                        })
                    })
                })
            }
            // 用例总时长兜底：到时关闭会话中断卡住的步骤，步骤间不再继续
            if (deadline !== null) {
                timeoutTimer = setTimeout(() => {
                    timedOut = true
                    log.warn('执行超时，关闭浏览器会话中断当前步骤', {
                        executionId,
                        executionTimeoutMs,
                    })
                    session?.close().catch((error) => {
                        log.warn('执行超时关闭浏览器会话失败', {
                            executionId,
                            reason: toErrorReason(error),
                        })
                    })
                }, Math.max(0, deadline - Date.now()))
                timeoutTimer.unref?.()
            }
            const executor = createSessionStepExecutor({
                page: session.page,
                config,
                log,
            })

            // 单步失败不中断后续步骤，全部执行完再判定整体状态；取消与超时在步骤间生效
            stepResults = await executeSteps({
                executor,
                steps: checked.resolvedSteps,
                runStep: (stepExecutor, step) =>
                    runStep(stepExecutor, step, values, secretKeys),
                executionLogger,
                fields,
                log,
                cancellation,
                deadline,
            })
        } catch (error) {
            if (timedOut && !cancellation?.isCancelled()) {
                log.warn('执行过程超时，回传超时结果', {
                    executionId,
                    executedSteps: stepResults.length,
                    executionTimeoutMs,
                })
                const artifactUrls = await artifacts.finalize({
                    session,
                    fields,
                    executionId,
                })
                return {
                    precheck: checked,
                    result: buildFailureResult({
                        executionId,
                        startedAt,
                        errorMessage: `执行超时：超过 ${executionTimeoutMs} ms`,
                        steps: stepResults,
                        ...artifactUrls,
                    }),
                }
            }
            if (cancellation?.isCancelled()) {
                log.info('执行过程收到取消，回传取消结果', {
                    executionId,
                    executedSteps: stepResults.length,
                })
                const artifactUrls = await artifacts.finalize({
                    session,
                    fields,
                    executionId,
                })
                return {
                    precheck: checked,
                    result: buildCancelledResult({
                        executionId,
                        startedAt,
                        steps: stepResults,
                        ...artifactUrls,
                    }),
                }
            }
            const reason = toErrorReason(error)
            log.error('执行过程异常', {executionId, reason})
            await executionLogger.publish(
                fields,
                LOG_LEVEL.ERROR,
                `${EXECUTION_ERROR_PREFIX}${reason}`,
            )
            const artifactUrls = await artifacts.finalize({
                session,
                fields,
                executionId,
            })
            return {
                precheck: checked,
                result: buildFailureResult({
                    executionId,
                    startedAt,
                    failedStep:
                        stepResults.find((item) => item.errorMessage)
                            ?.stepOrder ?? null,
                    errorMessage: `${EXECUTION_ERROR_PREFIX}${reason}`.slice(
                        0,
                        TEXT_LIMIT.ERROR_MESSAGE,
                    ),
                    steps: stepResults,
                    ...artifactUrls,
                }),
            }
        } finally {
            if (timeoutTimer) {
                clearTimeout(timeoutTimer)
                timeoutTimer = null
            }
            unsubscribeCancel?.()
            cancellation?.release()
        }

        const artifactUrls = await artifacts.finalize({
            session,
            fields,
            executionId,
        })
        if (cancellation?.isCancelled()) {
            log.info('用例已取消，停止后续步骤', {
                executionId,
                executedSteps: stepResults.length,
            })
            return {
                precheck: checked,
                result: buildCancelledResult({
                    executionId,
                    startedAt,
                    steps: stepResults,
                    ...artifactUrls,
                }),
            }
        }
        // 定时器可能尚未触发，但步骤间已因超过截止时间停止
        if (timedOut || (deadline !== null && Date.now() >= deadline)) {
            log.warn('用例执行超时，回传超时结果', {
                executionId,
                executedSteps: stepResults.length,
                executionTimeoutMs,
            })
            return {
                precheck: checked,
                result: buildFailureResult({
                    executionId,
                    startedAt,
                    errorMessage: `执行超时：超过 ${executionTimeoutMs} ms`,
                    steps: stepResults,
                    ...artifactUrls,
                }),
            }
        }
        const failedSteps = stepResults.filter((item) => item.errorMessage)
        const firstFailed = failedSteps[0] ?? null
        const status =
            failedSteps.length === 0
                ? EXECUTION_STATUS.PASSED
                : EXECUTION_STATUS.FAILED
        const durationMs = Date.now() - startedAt.getTime()
        const result = buildResultMessage({
            executionId,
            status,
            startTime: formatLocalDateTime(startedAt),
            endTime: formatLocalDateTime(new Date()),
            durationMs,
            failedStep: firstFailed ? firstFailed.stepOrder : null,
            errorMessage: firstFailed
                ? `步骤 ${firstFailed.stepOrder} 失败：${maskSecrets(
                    firstFailed.errorMessage,
                    values,
                    secretKeys,
                )}`
                : null,
            steps: stepResults,
            ...artifactUrls,
        })

        log.info('用例执行完成', {
            ...fields,
            status,
            durationMs,
            failedStep: result.failedStep,
        })
        await executionLogger.publish(
            fields,
            status === EXECUTION_STATUS.PASSED
                ? LOG_LEVEL.INFO
                : LOG_LEVEL.WARN,
            `用例执行${status === EXECUTION_STATUS.PASSED ? '通过' : '失败'}，耗时 ${durationMs} ms`,
        )
        return {precheck: checked, result}
    }

    return {run}
}
