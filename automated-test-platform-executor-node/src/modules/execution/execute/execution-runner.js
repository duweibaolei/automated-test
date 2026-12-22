/**
 * 普通用例执行编排
 * 依次完成预检、浏览器会话、逐步骤执行、产物收尾和结果汇总，异常也必须生成结果
 *
 * @Author ByDWL
 */

import {EXECUTION_ERROR_PREFIX, EXECUTION_STATUS, LOG_LEVEL,} from '../../../constants/index.js'
import {toErrorReason} from '../../../shared/error-message.js'
import {maskStepResult} from '../context/variables/secret-masker.js'
import {buildCancelledResult} from '../result/result-builder.js'
import {createSessionStepExecutor} from '../step/executor/step-executor.js'
import {createExecutionArtifacts} from './artifact/execution-artifacts.js'
import {createExecutionLogger} from './logging/execution-logger.js'
import {
    buildCancelledOutcome,
    buildExecutionErrorResult,
    buildFinalOutcome,
    buildPrecheckErrorResult,
    buildTimeoutResult,
} from './execution-outcome.js'
import {createExecutionSessionManager} from './execution-session.js'
import {prepareExecution} from './preparation/execution-preparation.js'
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
    const sessionManager = createExecutionSessionManager({config, log})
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

        const prepared = await prepareExecution({
            config,
            log,
            executionLogger,
            message,
            executionId,
            fields,
        })
        const {checked} = prepared
        if (prepared.failed) {
            cancellation?.release()
            return {
                precheck: checked,
                result: buildPrecheckErrorResult(startedAt, executionId, checked),
            }
        }
        const {values, secretKeys} = prepared

        /**
         * 收尾产物并组装终态返回
         *
         * @param {object|null} session 浏览器会话
         * @param {Function} buildResult 结果构造器
         * @returns {Promise<object>} 终态返回
         */
        async function finishWithArtifacts(session, buildResult) {
            const artifactUrls = await artifacts.finalize({
                session,
                fields,
                executionId,
            })
            return {precheck: checked, result: buildResult(artifactUrls)}
        }

        let opened = null
        let stepResults = []
        try {
            opened = await sessionManager.open({
                browserManager,
                message,
                executionId,
                cancellation,
                startedAt,
            })
            const executor = createSessionStepExecutor({
                page: opened.session.page,
                config,
                log,
                loginConfig: message?.loginConfig ?? null,
                baseUrl: checked.contexts.baseUrl,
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
                deadline: opened.deadline,
            })
        } catch (error) {
            const activeSession = opened?.session ?? null
            if (opened?.isTimedOut() && !cancellation?.isCancelled()) {
                log.warn('执行过程超时，回传超时结果', {
                    executionId,
                    executedSteps: stepResults.length,
                    executionTimeoutMs: opened.executionTimeoutMs,
                })
                return finishWithArtifacts(activeSession, (artifactUrls) =>
                    buildTimeoutResult({
                        executionId,
                        startedAt,
                        executionTimeoutMs: opened.executionTimeoutMs,
                        steps: stepResults,
                        artifactUrls,
                    }),
                )
            }
            if (cancellation?.isCancelled()) {
                log.info('执行过程收到取消，回传取消结果', {
                    executionId,
                    executedSteps: stepResults.length,
                })
                return finishWithArtifacts(activeSession, (artifactUrls) =>
                    buildCancelledOutcome({
                        executionId,
                        startedAt,
                        steps: stepResults,
                        artifactUrls,
                    }),
                )
            }
            const reason = toErrorReason(error)
            log.error('执行过程异常', {executionId, reason})
            await executionLogger.publish(
                fields,
                LOG_LEVEL.ERROR,
                `${EXECUTION_ERROR_PREFIX}${reason}`,
            )
            return finishWithArtifacts(activeSession, (artifactUrls) =>
                buildExecutionErrorResult({
                    executionId,
                    startedAt,
                    error,
                    steps: stepResults,
                    artifactUrls,
                }),
            )
        } finally {
            opened?.dispose()
            cancellation?.release()
        }

        const artifactUrls = await artifacts.finalize({
            session: opened?.session ?? null,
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
                result: buildCancelledOutcome({
                    executionId,
                    startedAt,
                    steps: stepResults,
                    artifactUrls,
                }),
            }
        }
        // 定时器可能尚未触发，但步骤间已因超过截止时间停止
        if (
            opened?.isTimedOut() ||
            (opened?.deadline !== null &&
                opened?.deadline !== undefined &&
                Date.now() >= opened.deadline)
        ) {
            log.warn('用例执行超时，回传超时结果', {
                executionId,
                executedSteps: stepResults.length,
                executionTimeoutMs: opened.executionTimeoutMs,
            })
            return {
                precheck: checked,
                result: buildTimeoutResult({
                    executionId,
                    startedAt,
                    executionTimeoutMs: opened.executionTimeoutMs,
                    steps: stepResults,
                    artifactUrls,
                }),
            }
        }
        const final = buildFinalOutcome({
            executionId,
            startedAt,
            steps: stepResults,
            artifactUrls,
            values,
            secretKeys,
        })
        log.info('用例执行完成', {
            ...fields,
            status: final.status,
            durationMs: final.durationMs,
            failedStep: final.result.failedStep,
        })
        await executionLogger.publish(
            fields,
            final.status === EXECUTION_STATUS.PASSED
                ? LOG_LEVEL.INFO
                : LOG_LEVEL.WARN,
            `用例执行${final.status === EXECUTION_STATUS.PASSED ? '通过' : '失败'}，耗时 ${final.durationMs} ms`,
        )
        return {precheck: checked, result: final.result}
    }

    return {run}
}
