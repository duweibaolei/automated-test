/**
 * 元素定位回退执行
 * 按主定位、备份定位顺序尝试，主定位失败且存在备份时记录告警
 *
 * @Author ByDWL
 */

import {LOCATOR_STRATEGY} from '../../../../constants/index.js'
import {toSelector} from './locator-selector.js'
import {toErrorMessage} from '../../../../shared/error-message.js'

/**
 * 创建定位执行器
 *
 * @param {object} params 依赖
 * @param {object} params.page Playwright 页面对象
 * @param {object} params.log 日志器
 * @returns {object} 定位执行器
 */
export function createLocatorRunner({page, log}) {
    /**
     * 依次尝试主定位与备份定位
     *
     * @param {object} mapped 动作描述
     * @param {Function} operation 定位操作
     * @returns {Promise<string|null>} 使用的定位
     */
    async function withLocator(mapped, operation) {
        const specs = [
            mapped.locator
                ? {spec: mapped.locator, strategy: LOCATOR_STRATEGY.PRIMARY}
                : null,
            mapped.backupLocator
                ? {
                    spec: mapped.backupLocator,
                    strategy: LOCATOR_STRATEGY.BACKUP,
                }
                : null,
        ].filter(Boolean)

        if (specs.length === 0) {
            return await operation(null, null)
        }

        let lastError = null
        for (const {spec, strategy} of specs) {
            const locator = page.locator(toSelector(spec))
            const used = `${strategy}:${spec.type}:${spec.value}`
            try {
                await operation(locator, used)
                return used
            } catch (error) {
                lastError = error
                if (strategy === LOCATOR_STRATEGY.PRIMARY && specs.length > 1) {
                    log.warn('主定位执行失败，尝试备份定位', {
                        actionType: mapped.actionType,
                        locatorType: spec.type,
                        locator: spec.value,
                        reason: toErrorMessage(error),
                    })
                }
            }
        }
        throw lastError
    }

    return {withLocator}
}
