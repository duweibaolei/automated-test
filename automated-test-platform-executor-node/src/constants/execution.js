/**
 * 执行协议常量
 * 统一维护执行状态、调试事件、错误码、密钥版本与产物缺省配置
 *
 * @Author ByDWL
 */

export const SCHEMA_VERSION = Object.freeze({
    LEGACY: 1,
    CONTEXT: 2,
})

export const DEFAULT_MAX_SCHEMA_VERSION = SCHEMA_VERSION.CONTEXT

// 执行异常兜底消息前缀
export const EXECUTION_ERROR_PREFIX = '执行异常：'

// 结果投递失败登记的重跑原因，重跑时作为 retryReason 输出
export const RESULT_PUBLISH_FAILED = 'result-publish-failed'

export const EXECUTION_STATUS = Object.freeze({
    PASSED: 'passed',
    FAILED: 'failed',
    ERROR: 'error',
    CANCELLED: 'cancelled',
})

// 执行指令幂等窗口，覆盖断线重投与连续重复投递的最大时间差
export const EXECUTION_DEDUPE_TTL_MS = 1800000
export const EXECUTION_DEDUPE_MAX_ENTRIES = 5000
// 可重试失败允许的重跑次数，超出后重投只确认不再执行
export const EXECUTION_DEDUPE_MAX_RETRY = 1

export const DEBUG_EVENT = Object.freeze({
    STEP: 'STEP',
    FAILED: 'FAILED',
    COMPLETED: 'COMPLETED',
    EXPIRED: 'EXPIRED',
    STOPPED: 'STOPPED',
})

export const DEBUG_COMMAND = Object.freeze({
    NEXT: 'NEXT',
    CONTINUE: 'CONTINUE',
    STOP: 'STOP',
})

export const PRECHECK_ERROR_CODE = Object.freeze({
    UNSUPPORTED_SCHEMA_VERSION: 'UNSUPPORTED_SCHEMA_VERSION',
    CONTEXT_MISSING: 'CONTEXT_MISSING',
})

export const ASSERT_RESULT = Object.freeze({
    FAIL: 0,
    PASS: 1,
})

export const LOCATOR_STRATEGY = Object.freeze({
    PRIMARY: 'primary',
    BACKUP: 'backup',
})

// 步骤映射后的执行类别
export const STEP_KIND = Object.freeze({
    NAVIGATE: 'navigate',
    ACTION: 'action',
    ASSERT: 'assert',
    LOGIN: 'login',
    UNSUPPORTED: 'unsupported',
})

// 执行产物类型，与服务端上传接口取值一致
export const ARTIFACT_KIND = Object.freeze({
    SCREENSHOT: 'screenshot',
    VIDEO: 'video',
})

export const SCREENSHOT_FILE_NAME = 'screenshot.png'

// 产物上传接口路径与认证头，与服务端节点接口契约一致
export const ARTIFACT_UPLOAD_PATH = '/api/open-actions'
export const NODE_TOKEN_HEADER = 'X-Exec-Node-Token'
export const DEFAULT_ARTIFACT_FILE_EXTENSION = 'png'
export const DEFAULT_OCTET_STREAM_CONTENT_TYPE = 'application/octet-stream'

export const SECRET_CIPHER_PREFIX = Object.freeze({
    V1: 'v1:',
})

export const DEFAULT_SCREENSHOT_ENABLED = true
export const DEFAULT_VIDEO_ENABLED = false
export const DEFAULT_ARTIFACT_ENABLED = true
export const DEFAULT_ARTIFACT_BASE_URL = 'http://localhost:8080'
export const DEFAULT_ARTIFACT_TIMEOUT_MS = 30000

// 调试执行器内部结果摘要，与回传的大写调试事件区分
export const DEBUG_RUN_STATUS = Object.freeze({
    FAILED: 'failed',
    COMPLETED: 'completed',
    EXPIRED: 'expired',
    STOPPED: 'stopped',
})

// 平台步骤动作类型，别名映射统一在 step-mapper 维护
export const ACTION_TYPE = Object.freeze({
    NAVIGATE: 'navigate',
    GOTO: 'goto',
    CLICK: 'click',
    DOUBLE_CLICK: 'doubleClick',
    FILL: 'fill',
    INPUT: 'input',
    CLEAR: 'clear',
    PRESS: 'press',
    SELECT: 'select',
    HOVER: 'hover',
    SCROLL: 'scroll',
    SCROLL_INTO_VIEW: 'scrollIntoView',
    CHECK: 'check',
    UNCHECK: 'uncheck',
    WAIT_FOR: 'waitFor',
    ASSERT: 'assert',
    ASSERT_TEXT: 'assertText',
    ASSERT_VISIBLE: 'assertVisible',
    ASSERT_VALUE: 'assertValue',
    ASSERT_URL: 'assertUrl',
    ASSERT_ATTRIBUTE: 'assertAttribute',
    LOGIN: 'login',
})

// 归一化后的断言类型
export const ASSERT_TYPE = Object.freeze({
    TEXT_MATCH: 'text_match',
    VISIBLE: 'visible',
    VALUE_CONTAINS: 'value_contains',
    URL_CONTAINS: 'url_contains',
    ATTRIBUTE: 'attribute',
})

// 平台支持的元素定位类型
export const LOCATOR_TYPE = Object.freeze({
    CSS: 'css',
    XPATH: 'xpath',
    ID: 'id',
    DATA_TESTID: 'data-testid',
    NAME: 'name',
    PLACEHOLDER: 'placeholder',
    TEXT: 'text',
    ROLE: 'role',
})
