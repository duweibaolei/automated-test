package com.dwl.web.system.resource;

import com.dwl.common.enums.action.ActionOperation;
import com.dwl.common.enums.system.resource.SystemResourceType;
import com.dwl.service.system.application.command.gitrepository.CreateGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.DeleteGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.SyncRepositoryBranchesCommand;
import com.dwl.service.system.application.command.gitrepository.UpdateGitRepositoryCommand;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryDetailQuery;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryPageQuery;
import com.dwl.service.system.application.query.gitrepository.RepositoryBranchListQuery;
import com.dwl.service.system.application.service.gitrepository.GitRepositoryApplicationService;
import com.dwl.web.system.action.SystemActionBinder;
import com.dwl.web.system.action.SystemActionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_REPO_READ;
import static com.dwl.common.constant.system.PermissionConstant.SYSTEM_REPO_WRITE;

/**
 * Git 仓库资源处理器
 *
 * @Author ByDWL
 */
@Component
@RequiredArgsConstructor
@SystemResource(value = SystemResourceType.GIT_REPOSITORY,
        readAuthority = SYSTEM_REPO_READ, writeAuthority = SYSTEM_REPO_WRITE)
public class GitRepositoryResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link GitRepositoryApplicationService} */
    private final GitRepositoryApplicationService gitRepositoryApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 分页查询 Git 仓库
     *
     * @param request 系统动作请求
     * @return Git 仓库分页结果
     */
    @ResourceOperation(ActionOperation.PAGE)
    public Object page(SystemActionRequest request) {
        return gitRepositoryApplicationService.page(
                binder.bindPage(request, GitRepositoryPageQuery.class));
    }

    /**
     * 查询 Git 仓库详情
     *
     * @param request 系统动作请求
     * @return Git 仓库详情
     */
    @ResourceOperation(ActionOperation.DETAIL)
    public Object detail(SystemActionRequest request) {
        return gitRepositoryApplicationService.getDetail(
                GitRepositoryDetailQuery.builder().repoId(binder.requireId(request)).build());
    }

    /**
     * 查询仓库分支列表
     *
     * @param request 系统动作请求
     * @return 分支列表
     */
    @ResourceOperation(ActionOperation.LIST)
    public Object list(SystemActionRequest request) {
        return gitRepositoryApplicationService.listBranches(
                RepositoryBranchListQuery.builder().repoId(binder.requireId(request)).build());
    }

    /**
     * 创建 Git 仓库
     *
     * @param request 系统动作请求
     * @return 新仓库 ID
     */
    @ResourceOperation(value = ActionOperation.CREATE, write = true)
    public Object create(SystemActionRequest request) {
        return String.valueOf(gitRepositoryApplicationService.create(
                binder.bind(request, CreateGitRepositoryCommand.class)));
    }

    /**
     * 更新 Git 仓库
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.UPDATE, write = true)
    public Object update(SystemActionRequest request) {
        UpdateGitRepositoryCommand command = binder.bindWithId(
                request, UpdateGitRepositoryCommand.class, "repoId");
        gitRepositoryApplicationService.update(command);
        return null;
    }

    /**
     * 删除 Git 仓库
     *
     * @param request 系统动作请求
     * @return 空结果
     */
    @ResourceOperation(value = ActionOperation.DELETE, write = true)
    public Object delete(SystemActionRequest request) {
        gitRepositoryApplicationService.delete(DeleteGitRepositoryCommand.builder()
                .repoId(binder.requireId(request)).build());
        return null;
    }

    /**
     * 同步仓库分支
     *
     * @param request 系统动作请求
     * @return 同步结果
     */
    @ResourceOperation(value = ActionOperation.SYNC_BRANCHES, write = true)
    public Object syncBranches(SystemActionRequest request) {
        return gitRepositoryApplicationService.syncBranches(
                SyncRepositoryBranchesCommand.builder().repoId(binder.requireId(request)).build());
    }
}
