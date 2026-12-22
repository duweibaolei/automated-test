/**
 * Playwright 定位选择器转换
 * 将平台定位类型和值转换为 Playwright 可识别的选择器，未知类型按 CSS 处理
 *
 * @Author ByDWL
 */

import {LOCATOR_TYPE} from '../../../../constants/index.js'

const SELECTOR_PREFIX = Object.freeze({
    XPATH: 'xpath=',
    ID: '[id="',
    DATA_TESTID: '[data-testid="',
    NAME: '[name="',
    PLACEHOLDER: '[placeholder="',
    TEXT: 'text=',
    ROLE: 'role=',
})

const ATTRIBUTE_SELECTOR_SUFFIX = '"]'

/**
 * 把定位类型转换为 Playwright 选择器
 *
 * @param {object} spec 定位描述
 * @returns {string} Playwright 选择器
 */
export function toSelector(spec) {
    const value = spec?.value ?? ''
    switch (spec?.type) {
        case LOCATOR_TYPE.CSS:
            return value
        case LOCATOR_TYPE.XPATH:
            return `${SELECTOR_PREFIX.XPATH}${value}`
        case LOCATOR_TYPE.ID:
            return `${SELECTOR_PREFIX.ID}${value}${ATTRIBUTE_SELECTOR_SUFFIX}`
        case LOCATOR_TYPE.DATA_TESTID:
            return `${SELECTOR_PREFIX.DATA_TESTID}${value}${ATTRIBUTE_SELECTOR_SUFFIX}`
        case LOCATOR_TYPE.NAME:
            return `${SELECTOR_PREFIX.NAME}${value}${ATTRIBUTE_SELECTOR_SUFFIX}`
        case LOCATOR_TYPE.PLACEHOLDER:
            return `${SELECTOR_PREFIX.PLACEHOLDER}${value}${ATTRIBUTE_SELECTOR_SUFFIX}`
        case LOCATOR_TYPE.TEXT:
            return `${SELECTOR_PREFIX.TEXT}${value}`
        case LOCATOR_TYPE.ROLE:
            return `${SELECTOR_PREFIX.ROLE}${value}`
        default:
            return value
    }
}
