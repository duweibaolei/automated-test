/**
 * 执行节点默认值常量与浏览器/范围类型枚举
 * 节点伸缩配置缺省时的回退值，与后端默认口径保持一致
 *
 * @Author ByDWL
 */

// 最小实例数缺省值
export const DEFAULT_MIN_INSTANCES = 1

// 最大实例数缺省值
export const DEFAULT_MAX_INSTANCES = 5

// 浏览器类型枚举，与后端 BrowserType 字段取值一致
export enum BROWSER_TYPE {
    CHROMIUM = 'chromium',
    FIREFOX = 'firefox',
    WEBKIT = 'webkit',
    EDGE = 'edge',
    API = 'api',
    ANDROID = 'android',
    IOS = 'ios',
}

// 默认浏览器类型
export const DEFAULT_BROWSER_TYPE = BROWSER_TYPE.CHROMIUM

// 任务数据缺省并发数（新建表单的显式默认值由各场景单独维护）
export const DEFAULT_TASK_CONCURRENCY = 1

// 任务数据缺省失败重试次数
export const DEFAULT_TASK_RETRY_COUNT = 0

// 节点数据缺省最大并发数（新增节点表单的显式默认值单独维护）
export const DEFAULT_NODE_MAX_CONCURRENCY = 1

// 回归任务名称最大长度
export const REGRESSION_TASK_NAME_MAX_LENGTH = 256

// 创建任务时的用例范围枚举
export enum TASK_CASE_SCOPE {
    CASE_SET = 'case_set',
    MODULE = 'module',
    LINK = 'link',
}
