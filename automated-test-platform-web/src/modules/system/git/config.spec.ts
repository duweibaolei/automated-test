/**
 * Git 仓库认证方式配置测试
 *
 * @Author ByDWL
 */
import {readFileSync} from 'node:fs'
import {dirname, resolve} from 'node:path'
import {fileURLToPath} from 'node:url'
import {describe, expect, it} from 'vitest'
import {
    createGitRepositoryForm,
    createGitRepositoryFormFields,
    CREDENTIAL_LABELS,
    CREDENTIAL_OPTIONS,
    credentialLabel,
    DEFAULT_CREDENTIAL_TYPE,
} from './config'
import type {GitRepositoryItem} from './types'

// 后端 CredentialType 枚举源文件，作为认证方式编码的唯一事实来源
const BACKEND_CREDENTIAL_ENUM = resolve(
    dirname(fileURLToPath(import.meta.url)),
    '../../../../../automated-test-platform-server/automated-test-platform-common/src/main/java/com/dwl/common/enums/system/CredentialType.java',
)

// 旧版前端遗留的认证方式取值，接口已不接受
const LEGACY_CREDENTIAL_TYPES = ['ssh', 'token', 'password']

/**
 * 从后端 CredentialType 枚举源码解析全部 code
 *
 * @returns 枚举编码列表
 */
function readBackendCredentialCodes(): string[] {
    const source = readFileSync(BACKEND_CREDENTIAL_ENUM, 'utf-8')
    const codes = [...source.matchAll(/[A-Z][A-Z0-9_]*\(\s*"([a-z0-9_]+)"/g)].map((match) => match[1])

    if (codes.length === 0) {
        throw new Error('未能从后端 CredentialType 枚举解析出认证方式编码')
    }
    return codes
}

describe('Git 仓库认证方式配置', () => {
    it('表单选项使用后端枚举码，且覆盖私钥、访问令牌与用户名密码', () => {
        expect(CREDENTIAL_OPTIONS.map((option) => option.value)).toEqual([
            'ssh_key',
            'access_token',
            'username_password',
        ])
    })

    it('表单选项不再出现旧版认证方式取值', () => {
        const values = CREDENTIAL_OPTIONS.map((option) => String(option.value))
        LEGACY_CREDENTIAL_TYPES.forEach((legacy) => {
            expect(values).not.toContain(legacy)
        })
    })

    it('文案映射覆盖后端 CredentialType 枚举的全部编码', () => {
        expect(Object.keys(CREDENTIAL_LABELS).sort()).toEqual(readBackendCredentialCodes().sort())
    })

    it('表单选项取值均来自后端枚举', () => {
        const backendCodes = readBackendCredentialCodes()
        CREDENTIAL_OPTIONS.forEach((option) => {
            expect(backendCodes).toContain(option.value)
        })
    })

    it('默认认证方式为后端枚举码', () => {
        expect(DEFAULT_CREDENTIAL_TYPE).toBe('ssh_key')
        expect(createGitRepositoryForm().credentialType).toBe('ssh_key')
    })

    it('编辑已有仓库时按记录回显认证方式', () => {
        const repository: GitRepositoryItem = {
            id: '1',
            repoName: 'automated-test-platform',
            repoUrl: 'git@github.com:duweibaolei/automated-test.git',
            branchDefault: 'master',
            credentialType: 'access_token',
            status: 1,
        }

        expect(createGitRepositoryForm(repository).credentialType).toBe('access_token')
    })

    it('认证方式选项文案取自同一份映射', () => {
        CREDENTIAL_OPTIONS.forEach((option) => {
            expect(option.label).toBe(CREDENTIAL_LABELS[option.value])
        })
    })

    it('认证方式表单字段复用同一份选项常量', () => {
        const credentialField = createGitRepositoryFormFields(false).find((field) => field.name === 'credentialType')

        expect(credentialField?.options).toBe(CREDENTIAL_OPTIONS)
    })

    it('认证方式文案统一为中文', () => {
        expect(credentialLabel('ssh_key')).toBe('SSH 私钥')
        expect(credentialLabel('access_token')).toBe('访问令牌')
        expect(credentialLabel('username_password')).toBe('用户名密码')
        expect(credentialLabel('signature_key')).toBe('签名密钥对')
        expect(credentialLabel('certificate')).toBe('证书')
        expect(credentialLabel('oauth2_client')).toBe('OAuth2 客户端凭据')
    })
})
