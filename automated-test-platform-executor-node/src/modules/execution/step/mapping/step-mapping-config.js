/**
 * 步骤映射配置
 * 维护平台动作别名、断言别名，以及每个动作对元素定位与值的要求
 *
 * @Author ByDWL
 */

import {ACTION_TYPE, ASSERT_TYPE, STEP_KIND,} from '../../../../constants/index.js'

// 动作对元素定位的要求，映射阶段据此决定是否拒绝缺少定位的步骤
export const LOCATOR_REQUIREMENT = Object.freeze({
    REQUIRED: 'required',
    OPTIONAL: 'optional',
    NONE: 'none',
})

export const ACTION_ALIASES = Object.freeze({
    [ACTION_TYPE.NAVIGATE]: {kind: STEP_KIND.NAVIGATE},
    [ACTION_TYPE.GOTO]: {kind: STEP_KIND.NAVIGATE},
    [ACTION_TYPE.CLICK]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.CLICK,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
    },
    [ACTION_TYPE.DOUBLE_CLICK]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.DOUBLE_CLICK,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
    },
    [ACTION_TYPE.FILL]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.FILL,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
        requiresValue: true,
    },
    [ACTION_TYPE.INPUT]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.FILL,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
        requiresValue: true,
    },
    [ACTION_TYPE.CLEAR]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.CLEAR,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
    },
    [ACTION_TYPE.PRESS]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.PRESS,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
        requiresValue: true,
    },
    [ACTION_TYPE.SELECT]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.SELECT,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
        requiresValue: true,
    },
    [ACTION_TYPE.HOVER]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.HOVER,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
    },
    [ACTION_TYPE.SCROLL]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.SCROLL,
        locator: LOCATOR_REQUIREMENT.OPTIONAL,
    },
    [ACTION_TYPE.SCROLL_INTO_VIEW]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.SCROLL_INTO_VIEW,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
    },
    [ACTION_TYPE.CHECK]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.CHECK,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
    },
    [ACTION_TYPE.UNCHECK]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.UNCHECK,
        locator: LOCATOR_REQUIREMENT.REQUIRED,
    },
    [ACTION_TYPE.WAIT_FOR]: {
        kind: STEP_KIND.ACTION,
        action: ACTION_TYPE.WAIT_FOR,
        locator: LOCATOR_REQUIREMENT.OPTIONAL,
    },
    [ACTION_TYPE.ASSERT]: {kind: STEP_KIND.ASSERT},
    [ACTION_TYPE.ASSERT_TEXT]: {
        kind: STEP_KIND.ASSERT,
        assertType: ASSERT_TYPE.TEXT_MATCH,
    },
    [ACTION_TYPE.ASSERT_VISIBLE]: {
        kind: STEP_KIND.ASSERT,
        assertType: ASSERT_TYPE.VISIBLE,
    },
    [ACTION_TYPE.ASSERT_VALUE]: {
        kind: STEP_KIND.ASSERT,
        assertType: ASSERT_TYPE.VALUE_CONTAINS,
    },
    [ACTION_TYPE.ASSERT_URL]: {
        kind: STEP_KIND.ASSERT,
        assertType: ASSERT_TYPE.URL_CONTAINS,
    },
    [ACTION_TYPE.ASSERT_ATTRIBUTE]: {
        kind: STEP_KIND.ASSERT,
        assertType: ASSERT_TYPE.ATTRIBUTE,
    },
    [ACTION_TYPE.LOGIN]: {kind: STEP_KIND.LOGIN},
})

export const ASSERT_TYPE_ALIASES = Object.freeze({
    text: ASSERT_TYPE.TEXT_MATCH,
    [ASSERT_TYPE.TEXT_MATCH]: ASSERT_TYPE.TEXT_MATCH,
    textMatch: ASSERT_TYPE.TEXT_MATCH,
    [ASSERT_TYPE.VISIBLE]: ASSERT_TYPE.VISIBLE,
    [ASSERT_TYPE.VALUE_CONTAINS]: ASSERT_TYPE.VALUE_CONTAINS,
    valueContains: ASSERT_TYPE.VALUE_CONTAINS,
    [ASSERT_TYPE.URL_CONTAINS]: ASSERT_TYPE.URL_CONTAINS,
    urlContains: ASSERT_TYPE.URL_CONTAINS,
    [ASSERT_TYPE.ATTRIBUTE]: ASSERT_TYPE.ATTRIBUTE,
})
