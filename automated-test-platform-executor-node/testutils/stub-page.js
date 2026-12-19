/**
 * 测试用页面替身
 * 实现执行器使用的最小 Playwright 页面接口，记录调用并按选择器返回文本
 *
 * @Author ByDWL
 */

/**
 * 创建页面替身
 *
 * @param {object} [options] 选项
 * @param {Record<string, string>} [options.texts] 选择器到文本的映射
 * @returns {object} 页面替身
 */
export function createStubPage(options = {}) {
    const texts = options.texts ?? {}
    const calls = []
    const currentUrl = {value: 'about:blank'}

    const page = {
        calls,
        async goto(url, config) {
            calls.push({op: 'goto', url, config})
            currentUrl.value = url
        },
        url() {
            return currentUrl.value
        },
        async waitForTimeout(ms) {
            calls.push({op: 'waitForTimeout', ms})
        },
        async evaluate(fn) {
            calls.push({op: 'evaluate', fn: String(fn).slice(0, 40)})
        },
        locator(selector) {
            return {
                async click(config) {
                    calls.push({
                        op: 'click',
                        selector,
                        timeout: config?.timeout,
                    })
                },
                async dblclick(config) {
                    calls.push({
                        op: 'dblclick',
                        selector,
                        timeout: config?.timeout,
                    })
                },
                async fill(value, config) {
                    calls.push({
                        op: 'fill',
                        selector,
                        value,
                        timeout: config?.timeout,
                    })
                },
                async press(value, config) {
                    calls.push({
                        op: 'press',
                        selector,
                        value,
                        timeout: config?.timeout,
                    })
                },
                async selectOption(value, config) {
                    calls.push({
                        op: 'selectOption',
                        selector,
                        value,
                        timeout: config?.timeout,
                    })
                },
                async hover(config) {
                    calls.push({
                        op: 'hover',
                        selector,
                        timeout: config?.timeout,
                    })
                },
                async check(config) {
                    calls.push({
                        op: 'check',
                        selector,
                        timeout: config?.timeout,
                    })
                },
                async uncheck(config) {
                    calls.push({
                        op: 'uncheck',
                        selector,
                        timeout: config?.timeout,
                    })
                },
                async scrollIntoViewIfNeeded(config) {
                    calls.push({
                        op: 'scrollIntoViewIfNeeded',
                        selector,
                        timeout: config?.timeout,
                    })
                },
                async waitFor(config) {
                    calls.push({
                        op: 'waitFor',
                        selector,
                        state: config?.state,
                        timeout: config?.timeout,
                    })
                },
                async textContent() {
                    calls.push({op: 'textContent', selector})
                    return texts[selector] ?? selector.replace(/[#.]/g, '')
                },
                async isVisible() {
                    calls.push({op: 'isVisible', selector})
                    return texts[selector] !== undefined
                },
                async inputValue() {
                    calls.push({op: 'inputValue', selector})
                    return texts[selector] ?? ''
                },
                async getAttribute(name) {
                    calls.push({op: 'getAttribute', selector, name})
                    return texts[selector] ?? null
                },
            }
        },
    }

    return page
}

/**
 * 创建浏览器管理器替身
 *
 * @param {object} page 页面替身
 * @returns {object} 管理器替身
 */
export function createStubBrowserManager(page) {
    const state = {opened: 0, closed: 0, lastBrowserType: null}
    return {
        state,
        async openSession({browserType}) {
            state.opened += 1
            state.lastBrowserType = browserType
            return {
                page,
                close: async () => {
                    state.closed += 1
                },
            }
        },
        async closeAll() {
        },
        startIdleReclaim() {
        },
        snapshot() {
            return {browsers: [], closing: false}
        },
    }
}
