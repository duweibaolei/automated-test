/**
 * 通用技术常量
 * 统一 Buffer 编码、日志预览和结果文本长度边界
 *
 * @Author ByDWL
 */

export const BUFFER_ENCODING = Object.freeze({
    UTF8: 'utf8',
    BASE64: 'base64',
})

export const TEXT_LIMIT = Object.freeze({
    ERROR_MESSAGE: 512,
    MESSAGE_PREVIEW: 200,
    ACTUAL_VALUE: 512,
    PRE_CONDITION: 200,
})
