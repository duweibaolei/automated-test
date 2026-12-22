/**
 * 敏感变量解密
 * 与服务端 EnvVariableCipher 对齐，使用 ATP_ENV_VAR_KEY 解密 v1 AES-GCM 密文
 *
 * @Author ByDWL
 */

import crypto from 'node:crypto'

import {BUFFER_ENCODING, ENV_KEYS, SECRET_CIPHER_PREFIX,} from '../../../../constants/index.js'

const IV_LENGTH = 12
const TAG_LENGTH = 16
const KEY_LENGTHS = new Set([16, 24, 32])
const AES_GCM = 'gcm'

let cachedRawKey = null
let cachedKey = null

/**
 * 解析 Base64 密钥
 *
 * @param {string} keyRaw Base64 密钥
 * @param {string} keyName 配置项名
 * @returns {Buffer} 密钥字节
 */
function parseKey(keyRaw, keyName) {
    const key = Buffer.from(keyRaw, BUFFER_ENCODING.BASE64)
    if (!KEY_LENGTHS.has(key.length)) {
        throw new Error(`${keyName} 解码后必须为 16、24 或 32 字节`)
    }
    return key
}

/**
 * 获取缓存密钥
 *
 * @param {string} keyRaw Base64 密钥
 * @param {string} keyName 配置项名
 * @returns {Buffer} 密钥字节
 */
function resolveKey(keyRaw, keyName) {
    if (cachedRawKey !== keyRaw || cachedKey === null) {
        cachedKey = parseKey(keyRaw, keyName)
        cachedRawKey = keyRaw
    }
    return cachedKey
}

/**
 * 判断是否为密文
 *
 * @param {unknown} value 变量值
 * @returns {boolean} 密文返回 true
 */
export function isEncrypted(value) {
    return (
        typeof value === 'string' &&
        value.startsWith(SECRET_CIPHER_PREFIX.V1)
    )
}

/**
 * 解密变量值
 * 非密文原样返回；缺少密钥或解密失败时抛错，避免把密文当作真实值
 *
 * @param {unknown} value 变量值
 * @param {string} [keyRaw] Base64 密钥，默认读取 ATP_ENV_VAR_KEY
 * @returns {unknown} 明文或原值
 */
export function decryptIfNeeded(
    value,
    keyRaw = process.env[ENV_KEYS.ATP_ENV_VAR_KEY],
) {
    if (!isEncrypted(value)) {
        return value
    }
    const keyName = ENV_KEYS.ATP_ENV_VAR_KEY
    if (typeof keyRaw !== 'string' || keyRaw === '') {
        throw new Error(`${keyName} 为解密敏感变量所必需`)
    }
    const key = resolveKey(keyRaw, keyName)
    const payload = Buffer.from(
        value.slice(SECRET_CIPHER_PREFIX.V1.length),
        BUFFER_ENCODING.BASE64,
    )
    if (payload.length <= IV_LENGTH + TAG_LENGTH) {
        throw new Error('敏感变量密文格式无效')
    }
    const iv = payload.subarray(0, IV_LENGTH)
    const tag = payload.subarray(payload.length - TAG_LENGTH)
    const encrypted = payload.subarray(IV_LENGTH, payload.length - TAG_LENGTH)
    const algorithm = `aes-${key.length * 8}-${AES_GCM}`
    const decipher = crypto.createDecipheriv(algorithm, key, iv)
    decipher.setAuthTag(tag)
    return Buffer.concat([
        decipher.update(encrypted),
        decipher.final(),
    ]).toString(BUFFER_ENCODING.UTF8)
}
