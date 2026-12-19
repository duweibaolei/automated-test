/**
 * Git 仓库配置接口
 *
 * @Author ByDWL
 */
import {systemResource} from '../../shared/action'

const gitRepositoryResource = systemResource('gitRepository')

// 分页查询 Git 仓库
export function pageGitRepositories(params: GitRepositoryQuery): Promise<PageResult<GitRepositoryItem>> {
    return gitRepositoryResource.page(params)
}

// 查询仓库详情
export function getGitRepository(id: Id): Promise<GitRepositoryItem> {
    return gitRepositoryResource.detail(id)
}

// 创建仓库
export function createGitRepository(payload: GitRepositoryPayload): Promise<Id> {
    return gitRepositoryResource.create(payload)
}

// 更新仓库
export function updateGitRepository(id: Id, payload: GitRepositoryPayload): Promise<void> {
    return gitRepositoryResource.update(id, payload)
}

// 删除仓库
export function deleteGitRepository(id: Id): Promise<void> {
    return gitRepositoryResource.remove(id)
}

// 查询仓库分支缓存
export function listRepositoryBranchesCached(id: Id): Promise<RepositoryBranchList> {
    return gitRepositoryResource.query('list', undefined, id)
}

// 同步仓库远端分支到缓存
export function syncRepositoryBranches(id: Id): Promise<RepositoryBranchList> {
    return gitRepositoryResource.command('sync_branches', {id})
}
