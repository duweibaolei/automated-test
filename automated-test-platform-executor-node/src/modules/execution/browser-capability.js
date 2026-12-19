/**
 * 浏览器能力校验
 * 未声明浏览器要求的旧消息视为兼容，声明值与节点类型忽略大小写比较
 *
 * @Author ByDWL
 */

/**
 * 判断节点是否支持消息要求的浏览器类型
 *
 * @param {unknown} required 消息要求的浏览器类型
 * @param {string} supported 节点浏览器类型
 * @returns {boolean} 是否兼容
 */
export function isBrowserCompatible(required, supported) {
    if (typeof required !== 'string' || required.trim() === '') {
        return true
    }
    return (
        String(supported ?? '')
            .trim()
            .toLowerCase() === required.trim().toLowerCase()
    )
}
