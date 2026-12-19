/**
 * 测试用例导入常量
 * 与后端支持的导入格式及单次导入行数上限保持一致
 *
 * @Author ByDWL
 */

// 用例资产来源（用例、业务链路与数据集共用取值）
export const CASE_SOURCE = {
    AUTO: 'auto',
    MANUAL: 'manual',
    HYBRID: 'hybrid',
    IMPORTED: 'imported',
} as const

// 用例导入文件格式
export const CASE_IMPORT_FORMAT = {
    CSV: 'csv',
    JSON: 'json',
} as const

// 单次导入最大行数
export const CASE_IMPORT_MAX_ROWS = 200

// 页面元素定位值最大长度
export const LOCATOR_VALUE_MAX_LENGTH = 512

// 测试用例统一动作编码
export const CASE_ACTION = {
    PAGE: 'page',
    DETAIL: 'detail',
    CREATE: 'create',
    UPDATE: 'update',
    DELETE: 'delete',
    GENERATE: 'generate',
    MERGE_GENERATED: 'merge-generated',
    RELATION: 'relation',
    LIST_STEPS: 'list-steps',
    STEP: 'step',
    LIST_VERSIONS: 'list-versions',
    ROLLBACK_VERSION: 'rollbackVersion',
} as const
