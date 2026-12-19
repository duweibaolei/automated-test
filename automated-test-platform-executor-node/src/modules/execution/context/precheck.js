/**
 * 执行指令预检
 * 在任何浏览器动作之前完成 P1-P5 校验，命中问题即返回错误，不降级为通过或跳过
 *
 * @Author ByDWL
 */

import {
    DEFAULT_MAX_SCHEMA_VERSION,
    EXECUTION_STATUS,
    PRECHECK_ERROR_CODE,
    SCHEMA_VERSION,
} from '../../../constants/index.js'
import {buildExecutionContext} from './variable-table.js'
import {extractPlaceholders, needsBaseUrl, resolveActionValue, resolveText,} from './variable-resolver.js'

/**
 * 读取消息契约版本，缺失按 v1 处理
 *
 * @param {object} message 执行指令消息
 * @returns {number} 契约版本
 */
export function readSchemaVersion(message) {
    const raw = message?.schemaVersion
    if (raw === undefined || raw === null) {
        return SCHEMA_VERSION.LEGACY
    }
    const parsed = Number(raw)
    return Number.isNaN(parsed) ? SCHEMA_VERSION.LEGACY : parsed
}

/**
 * 构建上下文缺失结果
 *
 * @param {string[]} contextMissing 缺失上下文
 * @param {Set<string>} missingKeys 未下发变量
 * @param {Set<string>} nullValuedKeys 空值变量
 * @param {string} baseUrl 基础地址
 * @returns {object} 预检失败结果
 */
function buildContextMissingResult(
    contextMissing,
    missingKeys,
    nullValuedKeys,
    baseUrl,
) {
    const reasons = []
    if (contextMissing.length) {
        reasons.push(`缺少 ${contextMissing.join(', ')}`)
    }
    if (missingKeys.size) {
        reasons.push(`未下发变量 ${[...missingKeys].join(', ')}`)
    }
    if (nullValuedKeys.size) {
        reasons.push(`变量值为空 ${[...nullValuedKeys].join(', ')}`)
    }
    return {
        status: EXECUTION_STATUS.ERROR,
        errorCode: PRECHECK_ERROR_CODE.CONTEXT_MISSING,
        errorMessage: `上下文不完整：${reasons.join('; ')}`,
        details: {
            baseUrl,
            missingContext: contextMissing,
            missingVariables: [...missingKeys],
            nullVariables: [...nullValuedKeys],
        },
    }
}

/**
 * 预检执行指令并解析步骤入参
 *
 * @param {object} message 执行指令消息
 * @param {object} [options] 选项
 * @param {number} [options.maxSchemaVersion] 支持的最高契约版本
 * @returns {object} 预检结果
 */
export function precheck(message, options = {}) {
    const maxSchemaVersion =
        options.maxSchemaVersion ?? DEFAULT_MAX_SCHEMA_VERSION
    const version = readSchemaVersion(message)

    // P1：拒绝高于节点支持范围的契约版本
    if (version > maxSchemaVersion) {
        return {
            status: EXECUTION_STATUS.ERROR,
            errorCode: PRECHECK_ERROR_CODE.UNSUPPORTED_SCHEMA_VERSION,
            errorMessage: `节点不支持 schemaVersion=${version}, 支持版本 <= ${maxSchemaVersion}`,
            details: {schemaVersion: version, maxSchemaVersion},
        }
    }

    const baseUrl =
        typeof message?.baseUrl === 'string' ? message.baseUrl.trim() : ''
    const contextMissing = []
    const missingKeys = new Set()
    const nullValuedKeys = new Set()

    // P2：v2 消息必须携带 baseUrl
    if (version >= SCHEMA_VERSION.CONTEXT && !baseUrl) {
        contextMissing.push('baseUrl')
    }

    const {values, secretKeys} = buildExecutionContext(message)
    const steps = Array.isArray(message?.steps) ? message.steps : []

    for (const step of steps) {
        for (const text of [step?.actionValue, step?.assertValue]) {
            for (const key of extractPlaceholders(text)) {
                if (!values.has(key)) {
                    // P3：引用变量未下发
                    missingKeys.add(key)
                } else if (values.get(key) === null) {
                    // P4：引用变量值为 null
                    nullValuedKeys.add(key)
                }
            }
        }
        // P5：相对导航地址缺少 baseUrl，v1 旧消息同样检查
        if (needsBaseUrl(step) && !baseUrl) {
            contextMissing.push(`step-${step.stepOrder}.baseUrl`)
        }
    }

    if (contextMissing.length || missingKeys.size || nullValuedKeys.size) {
        return buildContextMissingResult(
            contextMissing,
            missingKeys,
            nullValuedKeys,
            baseUrl,
        )
    }

    return {
        status: EXECUTION_STATUS.PASSED,
        schemaVersion: version,
        baseUrl,
        // 预检已完成一次解密，执行编排直接复用该上下文，避免二次解密
        variables: {values, secretKeys},
        contexts: {
            schemaVersion: version,
            baseUrl,
            preCondition: message?.preCondition ?? null,
            contextWarnings: Array.isArray(message?.contextWarnings)
                ? message.contextWarnings
                : [],
            dataSetId: message?.dataSetId ?? null,
            dataSetName: message?.dataSetName ?? null,
        },
        resolvedSteps: steps.map((step) => ({
            stepOrder: step.stepOrder,
            elementId: step.elementId ?? null,
            actionType: step.actionType,
            actionValue: resolveActionValue(step, baseUrl, values),
            assertType: step.assertType ?? null,
            assertValue: resolveText(step.assertValue, values),
            waitTimeout: step.waitTimeout,
            description: step.description ?? null,
            locatorType: step.locatorType ?? null,
            locatorValue: step.locatorValue ?? null,
            backupLocatorType: step.backupLocatorType ?? null,
            backupLocatorValue: step.backupLocatorValue ?? null,
        })),
    }
}
