/**
 * 单步执行编排
 * 根据动作映射调用导航、动作或断言执行器，并将异常转换为步骤失败结果
 *
 * @Author ByDWL
 */

import {
    ASSERT_RESULT,
    DEFAULT_NAVIGATION_TIMEOUT_MS,
    DEFAULT_STEP_TIMEOUT_MS,
    STEP_KIND,
} from '../../../../constants/index.js'
import {toErrorMessage} from '../../../../shared/error-message.js'
import {createActionExecutor} from '../action/action-executor.js'
import {createLocatorRunner} from '../action/locator-runner.js'
import {createAssertionExecutor} from '../assertion/assertion-executor.js'
import {createLoginExecutor} from '../login/login-executor.js'
import {mapStep} from '../mapping/step-mapper.js'
import {createStepBaseResult, isAssertAction, withDuration,} from './step-result.js'

const NAVIGATION_WAIT_UNTIL = 'load'

/**
 * 创建步骤执行器
 *
 * @param {object} params 依赖
 * @param {object} params.page Playwright 页面对象
 * @param {object} params.log 日志器
 * @param {number} [params.defaultStepTimeoutMs] 缺省步骤超时
 * @param {number} [params.navigationTimeoutMs] 导航超时
 * @param {object|null} [params.loginConfig] 目标系统登录配置
 * @param {string|null} [params.baseUrl] 环境基础地址
 * @returns {object} 步骤执行器
 */
function createStepExecutor({
                                page,
                                log,
                                defaultStepTimeoutMs = DEFAULT_STEP_TIMEOUT_MS,
                                navigationTimeoutMs = DEFAULT_NAVIGATION_TIMEOUT_MS,
                                loginConfig = null,
                                baseUrl = null,
                            }) {
    const locatorRunner = createLocatorRunner({page, log})
    const actionExecutor = createActionExecutor({page, locatorRunner})
    const assertionExecutor = createAssertionExecutor({page, locatorRunner})
    const loginExecutor = createLoginExecutor({page, log, loginConfig, baseUrl})

    /**
     * 判断步骤是否显式配置了正数等待超时
     *
     * @param {object} step 步骤
     * @returns {boolean} 是否配置
     */
    function hasStepTimeout(step) {
        const waitTimeout = Number(step?.waitTimeout)
        return Number.isFinite(waitTimeout) && waitTimeout > 0
    }

    /**
     * 执行导航步骤
     *
     * @param {object} mapped 动作描述
     * @param {object} step 原始步骤
     */
    async function navigate(mapped, step) {
        const timeout = hasStepTimeout(step)
            ? mapped.timeout
            : navigationTimeoutMs
        await page.goto(mapped.url, {
            timeout,
            waitUntil: NAVIGATION_WAIT_UNTIL,
        })
    }

    /**
     * 执行单个步骤
     *
     * @param {object} step 步骤
     * @returns {Promise<object>} 步骤结果
     */
    async function runStep(step) {
        const startedAt = Date.now()
        const mapped = mapStep(step, {defaultStepTimeoutMs})
        const base = createStepBaseResult(step)

        if (mapped.kind === STEP_KIND.UNSUPPORTED) {
            return withDuration(
                {
                    ...base,
                    assertPassed: isAssertAction(step)
                        ? ASSERT_RESULT.FAIL
                        : null,
                    errorMessage: mapped.reason,
                },
                startedAt,
            )
        }

        try {
            let outcome = {}
            if (mapped.kind === STEP_KIND.NAVIGATE) {
                await navigate(mapped, step)
            } else if (mapped.kind === STEP_KIND.ASSERT) {
                outcome = await assertionExecutor.execute(mapped)
            } else if (mapped.kind === STEP_KIND.LOGIN) {
                outcome = await loginExecutor.execute()
            } else {
                outcome = {locatorUsed: await actionExecutor.execute(mapped)}
            }
            return withDuration({...base, ...outcome}, startedAt)
        } catch (error) {
            return withDuration(
                {
                    ...base,
                    assertPassed:
                        mapped.kind === STEP_KIND.ASSERT
                            ? ASSERT_RESULT.FAIL
                            : null,
                    errorMessage: toErrorMessage(error),
                },
                startedAt,
            )
        }
    }

    return {runStep}
}

/**
 * 按节点配置创建绑定页面会话的步骤执行器
 * 普通执行与调试执行共用同一套超时与导航配置，避免两处各自装配
 *
 * @param {object} params 依赖
 * @param {object} params.page Playwright 页面对象
 * @param {object} params.config 节点配置
 * @param {object} params.log 日志器
 * @param {object|null} [params.loginConfig] 目标系统登录配置
 * @param {string|null} [params.baseUrl] 环境基础地址
 * @returns {object} 步骤执行器
 */
export function createSessionStepExecutor({page, config, log, loginConfig = null, baseUrl = null}) {
    return createStepExecutor({
        page,
        log,
        defaultStepTimeoutMs: config.browser.defaultStepTimeoutMs,
        navigationTimeoutMs: config.browser.navigationTimeoutMs,
        loginConfig,
        baseUrl,
    })
}
