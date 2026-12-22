/**
 * 断言执行与判定
 * 支持文本、可见性、输入值、URL 和元素属性断言
 *
 * @Author ByDWL
 */

import {ASSERT_RESULT, ASSERT_TYPE, LOCATOR_WAIT_STATE, TEXT_LIMIT,} from '../../../../constants/index.js'

const ATTRIBUTE_SEPARATOR = '='

/**
 * 读取断言实际值
 *
 * @param {object} locator Playwright 定位器
 * @param {object} mapped 动作描述
 * @param {unknown} expected 期望值
 * @returns {Promise<string|null>} 实际值
 */
async function readActual(locator, mapped, expected) {
    switch (mapped.assertType) {
        case ASSERT_TYPE.VISIBLE:
            return String(await locator.isVisible())
        case ASSERT_TYPE.VALUE_CONTAINS:
            return await locator.inputValue({timeout: mapped.timeout})
        case ASSERT_TYPE.ATTRIBUTE: {
            const attributeName =
                typeof expected === 'string' &&
                expected.includes(ATTRIBUTE_SEPARATOR)
                    ? expected.slice(0, expected.indexOf(ATTRIBUTE_SEPARATOR))
                    : String(expected ?? '')
            return await locator.getAttribute(attributeName, {
                timeout: mapped.timeout,
            })
        }
        case ASSERT_TYPE.TEXT_MATCH:
        default:
            return (
                (
                    await locator.textContent({timeout: mapped.timeout})
                )?.trim() ?? null
            )
    }
}

/**
 * 判定断言是否通过
 *
 * @param {string} assertType 断言类型
 * @param {unknown} actual 实际值
 * @param {unknown} expected 期望值
 * @returns {boolean} 是否通过
 */
function evaluateAssertion(assertType, actual, expected) {
    if (assertType === ASSERT_TYPE.VISIBLE) {
        return actual === 'true'
    }
    if (assertType === ASSERT_TYPE.ATTRIBUTE) {
        const expectedText =
            expected === null || expected === undefined ? '' : String(expected)
        if (expectedText.includes(ATTRIBUTE_SEPARATOR)) {
            return (
                String(actual ?? '') ===
                expectedText.slice(
                    expectedText.indexOf(ATTRIBUTE_SEPARATOR) + 1,
                )
            )
        }
        return actual !== null && actual !== undefined
    }
    if (actual === null || actual === undefined) {
        return false
    }
    const expectedText =
        expected === null || expected === undefined ? '' : String(expected)
    return String(actual).includes(expectedText)
}

/**
 * 描述断言失败
 *
 * @param {string} assertType 断言类型
 * @param {unknown} expected 期望值
 * @param {unknown} actual 实际值
 * @returns {string} 失败描述
 */
function describeAssertion(assertType, expected, actual) {
    return `断言类型 ${assertType}，期望 ${JSON.stringify(expected)}，实际 ${JSON.stringify(actual)}`
}

/**
 * 创建断言执行器
 *
 * @param {object} params 依赖
 * @param {object} params.page Playwright 页面对象
 * @param {object} params.locatorRunner 定位执行器
 * @returns {object} 断言执行器
 */
export function createAssertionExecutor({page, locatorRunner}) {
    /**
     * 执行 URL 包含断言
     *
     * @param {object} mapped 动作描述
     * @returns {object} 断言结果字段
     */
    function executeUrlAssertion(mapped) {
        const actual = page.url()
        const passed =
            typeof mapped.expected === 'string' &&
            actual.includes(mapped.expected)
        return {
            assertType: mapped.assertType,
            assertPassed: passed ? ASSERT_RESULT.PASS : ASSERT_RESULT.FAIL,
            actualValue: actual,
            errorMessage: passed
                ? null
                : `页面地址未包含期望值：${mapped.expected}`,
            locatorUsed: null,
        }
    }

    /**
     * 执行元素断言
     *
     * @param {object} mapped 动作描述
     * @returns {Promise<object>} 断言结果字段
     */
    async function executeElementAssertion(mapped) {
        const expected = mapped.expected
        let actual = null
        let locatorUsed = null
        await locatorRunner.withLocator(mapped, async (locator, used) => {
            locatorUsed = used
            await locator.waitFor({
                state: LOCATOR_WAIT_STATE.ATTACHED,
                timeout: mapped.timeout,
            })
            actual = await readActual(locator, mapped, expected)
            return used
        })

        const passed = evaluateAssertion(mapped.assertType, actual, expected)
        return {
            assertType: mapped.assertType,
            assertPassed: passed ? ASSERT_RESULT.PASS : ASSERT_RESULT.FAIL,
            actualValue:
                actual === null || actual === undefined
                    ? null
                    : String(actual).slice(0, TEXT_LIMIT.ACTUAL_VALUE),
            locatorUsed,
            errorMessage: passed
                ? null
                : `断言未通过：${describeAssertion(mapped.assertType, expected, actual)}`,
        }
    }

    /**
     * 执行断言
     *
     * @param {object} mapped 动作描述
     * @returns {Promise<object>} 断言结果字段
     */
    async function execute(mapped) {
        if (mapped.assertType === ASSERT_TYPE.URL_CONTAINS) {
            return executeUrlAssertion(mapped)
        }
        return await executeElementAssertion(mapped)
    }

    return {execute}
}
