/**
 * 敏感结果脱敏
 * 将错误信息和实际值中的敏感变量内容替换为固定掩码
 *
 * @Author ByDWL
 */

const MASK_TEXT = '***'

/**
 * 脱敏文本中的敏感变量值
 *
 * @param {unknown} text 原始文本
 * @param {Map<string, unknown>} values 变量表
 * @param {Set<string>} secretKeys 敏感键集合
 * @returns {unknown} 脱敏后的文本
 */
export function maskSecrets(text, values, secretKeys) {
    if (typeof text !== 'string' || !secretKeys || secretKeys.size === 0) {
        return text
    }
    let masked = text
    for (const key of secretKeys) {
        const value = values.get(key)
        if (value === null || value === undefined || String(value) === '') {
            continue
        }
        masked = masked.split(String(value)).join(MASK_TEXT)
    }
    return masked
}

/**
 * 脱敏步骤结果
 * 错误信息统一脱敏；实际值是否脱敏由调用方显式声明，普通执行与调试的口径差异在此保留
 *
 * @param {object} stepResult 步骤结果
 * @param {Map<string, unknown>} values 变量表
 * @param {Set<string>} secretKeys 敏感键集合
 * @param {object} options 选项
 * @param {boolean} options.includeActualValue 是否同时脱敏实际值
 * @returns {object} 脱敏后的步骤结果
 */
export function maskStepResult(
    stepResult,
    values,
    secretKeys,
    {includeActualValue},
) {
    stepResult.errorMessage = maskSecrets(
        stepResult.errorMessage,
        values,
        secretKeys,
    )
    if (includeActualValue) {
        stepResult.actualValue = maskSecrets(
            stepResult.actualValue,
            values,
            secretKeys,
        )
    }
    return stepResult
}
