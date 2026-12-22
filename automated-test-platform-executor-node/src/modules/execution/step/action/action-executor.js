/**
 * 浏览器动作执行
 * 负责点击、输入、选择、悬停、等待和滚动等具体 Playwright 操作
 *
 * @Author ByDWL
 */

import {
    ACTION_TYPE,
    DEFAULT_PRESS_KEY,
    LOCATOR_WAIT_STATE,
    MAX_WITHOUT_LOCATOR_WAIT_MS,
} from '../../../../constants/index.js'

/**
 * 创建动作执行器
 *
 * @param {object} params 依赖
 * @param {object} params.page Playwright 页面对象
 * @param {object} params.locatorRunner 定位执行器
 * @returns {object} 动作执行器
 */
export function createActionExecutor({page, locatorRunner}) {
    /**
     * 执行需要定位的动作
     *
     * @param {object} mapped 动作描述
     * @param {Function} invoke 定位器操作
     * @returns {Promise<string|null>} 使用的定位
     */
    async function runLocated(mapped, invoke) {
        return await locatorRunner.withLocator(
            mapped,
            async (locator, used) => {
                await invoke(locator)
                return used
            },
        )
    }

    /**
     * 执行等待动作
     *
     * @param {object} mapped 动作描述
     * @returns {Promise<string|null>} 使用的定位
     */
    async function waitFor(mapped) {
        if (!mapped.locator) {
            await page.waitForTimeout(
                Math.min(mapped.timeout, MAX_WITHOUT_LOCATOR_WAIT_MS),
            )
            return null
        }
        return await runLocated(mapped, async (locator) => {
            await locator.waitFor({
                state: LOCATOR_WAIT_STATE.VISIBLE,
                timeout: mapped.timeout,
            })
        })
    }

    /**
     * 执行滚动动作
     *
     * @param {object} mapped 动作描述
     * @returns {Promise<string|null>} 使用的定位
     */
    async function scroll(mapped) {
        if (!mapped.locator) {
            await page.evaluate(() => window.scrollBy(0, window.innerHeight))
            return null
        }
        return await runLocated(mapped, async (locator) => {
            await locator.scrollIntoViewIfNeeded({timeout: mapped.timeout})
        })
    }

    /**
     * 执行映射后的动作
     *
     * @param {object} mapped 动作描述
     * @returns {Promise<string|null>} 使用的定位
     */
    async function execute(mapped) {
        const {action, value, timeout} = mapped
        switch (action) {
            case ACTION_TYPE.CLICK:
                return await runLocated(mapped, (locator) =>
                    locator.click({timeout}),
                )
            case ACTION_TYPE.DOUBLE_CLICK:
                return await runLocated(mapped, (locator) =>
                    locator.dblclick({timeout}),
                )
            case ACTION_TYPE.FILL:
                return await runLocated(mapped, (locator) =>
                    locator.fill(value ?? '', {timeout}),
                )
            case ACTION_TYPE.CLEAR:
                return await runLocated(mapped, (locator) =>
                    locator.fill('', {timeout}),
                )
            case ACTION_TYPE.PRESS:
                return await runLocated(mapped, (locator) =>
                    locator.press(value ?? DEFAULT_PRESS_KEY, {timeout}),
                )
            case ACTION_TYPE.SELECT:
                return await runLocated(mapped, (locator) =>
                    locator.selectOption(value ?? '', {timeout}),
                )
            case ACTION_TYPE.HOVER:
                return await runLocated(mapped, (locator) =>
                    locator.hover({timeout}),
                )
            case ACTION_TYPE.CHECK:
                return await runLocated(mapped, (locator) =>
                    locator.check({timeout}),
                )
            case ACTION_TYPE.UNCHECK:
                return await runLocated(mapped, (locator) =>
                    locator.uncheck({timeout}),
                )
            case ACTION_TYPE.SCROLL_INTO_VIEW:
                return await runLocated(mapped, (locator) =>
                    locator.scrollIntoViewIfNeeded({timeout}),
                )
            case ACTION_TYPE.WAIT_FOR:
                return await waitFor(mapped)
            case ACTION_TYPE.SCROLL:
                return await scroll(mapped)
            default:
                throw new Error(`未实现的动作 action=${action}`)
        }
    }

    return {execute}
}
