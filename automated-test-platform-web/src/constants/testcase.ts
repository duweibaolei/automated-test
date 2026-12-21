/**
 * 测试用例导入常量与步骤枚举
 * 与后端支持的导入格式、定位类型、动作类型及统一动作编码保持一致
 *
 * @Author ByDWL
 */

// 用例资产来源（用例、业务链路与数据集共用取值）
export enum CASE_SOURCE {
    AUTO = 'auto',
    MANUAL = 'manual',
    HYBRID = 'hybrid',
    IMPORTED = 'imported',
}

// 用例导入文件格式
export enum CASE_IMPORT_FORMAT {
    CSV = 'csv',
    JSON = 'json',
}

// 单次导入最大行数
export const CASE_IMPORT_MAX_ROWS = 200

// 页面元素定位值最大长度
export const LOCATOR_VALUE_MAX_LENGTH = 512

// 元素定位类型，与后端 LocatorType 字段取值一致
export enum LOCATOR_TYPE {
    CSS = 'css',
    XPATH = 'xpath',
    ID = 'id',
    DATA_TESTID = 'data-testid',
    NAME = 'name',
}

// 步骤动作类型，与后端 ActionType 字段取值一致
export enum ACTION_TYPE {
    NAVIGATE = 'navigate',
    GOTO = 'goto',
    CLICK = 'click',
    DOUBLE_CLICK = 'doubleClick',
    FILL = 'fill',
    INPUT = 'input',
    CLEAR = 'clear',
    PRESS = 'press',
    SELECT = 'select',
    HOVER = 'hover',
    SCROLL = 'scroll',
    SCROLL_INTO_VIEW = 'scrollIntoView',
    CHECK = 'check',
    UNCHECK = 'uncheck',
    WAIT_FOR = 'waitFor',
    ASSERT = 'assert',
}

// 断言类型，与后端 AssertType 字段取值一致
export enum ASSERT_TYPE {
    TEXT_MATCH = 'text_match',
    VISIBLE = 'visible',
    VALUE_CONTAINS = 'value_contains',
    URL_CONTAINS = 'url_contains',
    ATTRIBUTE = 'attribute',
}

// 测试用例统一动作编码（API action 字符串映射，值含连字符）
export enum CASE_ACTION {
    PAGE = 'page',
    DETAIL = 'detail',
    CREATE = 'create',
    UPDATE = 'update',
    DELETE = 'delete',
    GENERATE = 'generate',
    MERGE_GENERATED = 'merge-generated',
    RELATION = 'relation',
    LIST_STEPS = 'list-steps',
    STEP = 'step',
    LIST_VERSIONS = 'list-versions',
    ROLLBACK_VERSION = 'rollbackVersion',
}
