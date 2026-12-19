/**
 * 本地时间格式化
 * 输出 Java LocalDateTime 可解析的日期时间文本
 *
 * @Author ByDWL
 */

const DATE_PARTS = Object.freeze({
    MONTH_OFFSET: 1,
    PAD_WIDTH: 2,
    MILLISECOND_WIDTH: 3,
})

/**
 * 数字左侧补零
 *
 * @param {number} value 原始数值
 * @param {number} [width] 目标宽度
 * @returns {string} 补零后的文本
 */
function pad(value, width = DATE_PARTS.PAD_WIDTH) {
    return String(value).padStart(width, '0')
}

/**
 * 格式化为毫秒精度本地时间
 *
 * @param {Date} date 时间
 * @returns {string} yyyy-MM-ddTHH:mm:ss.SSS
 */
export function formatLocalDateTime(date) {
    const year = date.getFullYear()
    const month = pad(date.getMonth() + DATE_PARTS.MONTH_OFFSET)
    const day = pad(date.getDate())
    const hour = pad(date.getHours())
    const minute = pad(date.getMinutes())
    const second = pad(date.getSeconds())
    const millisecond = pad(
        date.getMilliseconds(),
        DATE_PARTS.MILLISECOND_WIDTH,
    )
    return `${year}-${month}-${day}T${hour}:${minute}:${second}.${millisecond}`
}

/**
 * 格式化为秒级本地时间
 *
 * @param {Date} [date] 时间，缺省当前时间
 * @returns {string} yyyy-MM-ddTHH:mm:ss
 */
export function formatLocalSecond(date = new Date()) {
    return formatLocalDateTime(date).slice(0, -4)
}
