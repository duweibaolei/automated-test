/**
 * Git 仓库表格、认证选项与表单默认值
 *
 * @Author ByDWL
 */

import {ENABLE_STATUS} from '@/constants/status'

// Git 仓库表单状态
export interface GitRepositoryFormState {
    repoName: string
    repoUrl: string
    branchDefault: string
    credentialType: CredentialType
    credentialKey: string
    webhookUrl: string
    webhookSecret: string
    status: EnableStatus
}

// 构造 Git 仓库表单默认值
export function createGitRepositoryForm(repository?: GitRepositoryItem | null): GitRepositoryFormState {
    return {
        repoName: repository?.repoName ?? '',
        repoUrl: repository?.repoUrl ?? '',
        branchDefault: repository?.branchDefault ?? 'main',
        credentialType: repository?.credentialType ?? DEFAULT_CREDENTIAL_TYPE,
        credentialKey: '',
        webhookUrl: repository?.webhookUrl ?? '',
        webhookSecret: '',
        status: repository?.status ?? ENABLE_STATUS.ENABLED,
    }
}

// Git 仓库筛选模型
export interface GitRepositoryFilterState {
    keyword: string
}

// 仓库名称搜索沿用原输入框宽度与搜索事件
export const GIT_REPOSITORY_FILTER_FIELDS: FieldSchema<GitRepositoryFilterState>[] = [
    {
        name: 'keyword',
        type: 'search',
        placeholder: '按仓库名称搜索',
        props: {allowClear: true, style: {width: '240px'}},
    },
]

// 构造 Git 仓库表单字段，认证选项和编辑态均由页面传入
export function createGitRepositoryFormFields(isEditing: boolean): FieldSchema<GitRepositoryFormState>[] {
    return [
        {
            name: 'repoName',
            label: '仓库名称',
            required: true,
            requiredMessage: '请输入仓库名称',
            placeholder: '例如：automated-test-platform',
            span: 12,
        },
        {
            name: 'branchDefault',
            label: '默认分支',
            required: true,
            requiredMessage: '请输入默认分支',
            placeholder: 'main',
            span: 12,
        },
        {
            name: 'repoUrl',
            label: '仓库地址',
            required: true,
            requiredMessage: '请输入仓库地址',
            placeholder: 'git@github.com:org/repo.git',
        },
        {
            name: 'credentialType',
            label: '认证方式',
            type: 'select',
            required: true,
            requiredMessage: '请选择认证方式',
            options: CREDENTIAL_OPTIONS,
            span: 12,
        },
        {
            name: 'credentialKey',
            label: isEditing ? '凭证（留空则不修改）' : '凭证',
            type: 'password',
            placeholder: isEditing ? '已配置，留空保持原值' : 'SSH 私钥 / 访问令牌 / 用户名密码',
            span: 12,
        },
        {
            name: 'webhookUrl',
            label: 'WebHook 回调地址',
            sectionTitle: 'WebHook',
            placeholder: 'https://ci.example.com/hooks/git',
        },
        {
            name: 'webhookSecret',
            label: 'WebHook 密钥',
            type: 'password',
            placeholder: '用于校验回调签名',
        },
        {
            name: 'status',
            label: '状态',
            type: 'switch',
            visible: isEditing,
            props: {
                checkedChildren: '启用',
                unCheckedChildren: '禁用',
                checkedValue: 1,
                unCheckedValue: 0,
            },
        },
    ]
}

// Git 仓库表格列
export const GIT_REPOSITORY_TABLE_COLUMNS: TableColumnsType<GitRepositoryItem> = [
    {title: '仓库名称', dataIndex: 'repoName', key: 'repoName', width: 170},
    {title: '仓库地址', dataIndex: 'repoUrl', key: 'repoUrl'},
    {title: '默认分支', dataIndex: 'branchDefault', key: 'branchDefault', width: 130},
    {title: '认证方式', dataIndex: 'credentialType', key: 'credentialType', width: 120},
    {title: 'WebHook', dataIndex: 'webhookUrl', key: 'webhookUrl', width: 120},
    {title: '状态', dataIndex: 'status', key: 'status', width: 90},
    {title: '更新时间', dataIndex: 'updatedAt', key: 'updatedAt', width: 170},
    {title: '操作', key: 'action', width: 200, fixed: 'right'},
]

// 认证方式文案映射，与后端 CredentialType 枚举一一对应，是取值的唯一来源
export const CREDENTIAL_LABELS: Record<CredentialType, string> = {
    access_token: '访问令牌',
    username_password: '用户名密码',
    ssh_key: 'SSH 私钥',
    signature_key: '签名密钥对',
    certificate: '证书',
    oauth2_client: 'OAuth2 客户端凭据',
}

// 表单可选认证方式，与凭证输入框支持的私钥、访问令牌、用户名密码三类对应
const SELECTABLE_CREDENTIAL_TYPES: CredentialType[] = ['ssh_key', 'access_token', 'username_password']

// 表单默认认证方式
export const DEFAULT_CREDENTIAL_TYPE: CredentialType = 'ssh_key'

// 认证方式选项，取值与文案统一取自 CREDENTIAL_LABELS
export const CREDENTIAL_OPTIONS: SelectOption<CredentialType>[] = SELECTABLE_CREDENTIAL_TYPES.map((value) => ({
    label: CREDENTIAL_LABELS[value],
    value,
}))

// 取认证方式文案
export function credentialLabel(type: CredentialType): string {
    return CREDENTIAL_LABELS[type] ?? type
}
