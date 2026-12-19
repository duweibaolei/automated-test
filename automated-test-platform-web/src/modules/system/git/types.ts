/**
 * Git 仓库与分支类型，与后端 GitRepositoryVO / RepositoryBranchVO 对齐
 *
 * @Author ByDWL
 */
import type {EnableStatus, Id, PageQuery} from '@/types/common'

// 认证方式，与后端 CredentialType 枚举的 code 逐一对应
export type CredentialType =
    | 'access_token'
    | 'username_password'
    | 'ssh_key'
    | 'signature_key'
    | 'certificate'
    | 'oauth2_client'

// Git 仓库视图对象，对应 GitRepositoryVO（不含敏感字段）
export interface GitRepositoryItem {
    id: Id
    repoName: string
    repoUrl: string
    branchDefault: string
    credentialType: CredentialType
    webhookUrl?: string
    status: EnableStatus
    createdAt?: string
    updatedAt?: string
}

// 仓库分页查询参数
export interface GitRepositoryQuery extends PageQuery {
    repoName?: string
    status?: EnableStatus
}

// 仓库分支条目
export interface RepositoryBranchItem {
    branchName: string
    defaultBranch: boolean
}

// 仓库分支缓存，对应 RepositoryBranchListVO
export interface RepositoryBranchList {
    branches: RepositoryBranchItem[]
    syncedAt?: string
    stale: boolean
}

// 创建/更新 Git 仓库，对应 Create/UpdateGitRepositoryCommand
export interface GitRepositoryPayload {
    repoName: string
    repoUrl: string
    branchDefault: string
    credentialType: CredentialType
    credentialKey?: string
    webhookUrl?: string
    webhookSecret?: string
    status?: EnableStatus
}
