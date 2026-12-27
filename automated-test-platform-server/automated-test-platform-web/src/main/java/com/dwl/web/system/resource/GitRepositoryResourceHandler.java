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
public class GitRepositoryResourceHandler implements SystemResourceHandler {

    /** 协作依赖：{@link GitRepositoryApplicationService} */
    private final GitRepositoryApplicationService gitRepositoryApplicationService;
    /** 协作依赖：{@link SystemActionBinder} */
    private final SystemActionBinder binder;

    /**
     * 返回资源名称
     *
     * @return 资源名称
     */
    @Override
    public String resource() {
        return SystemResourceType.GIT_REPOSITORY.getCode();
    }

    /**
     * 返回读取权限码
     *
     * @return 读取权限码
     */
    @Override
    public String readAuthority() {
        return SYSTEM_REPO_READ;
    }

    /**
     * 返回写入权限码
     *
     * @return 写入权限码
     */
    @Override
    public String writeAuthority() {
        return SYSTEM_REPO_WRITE;
    }

    /**
     * 处理Git 仓库查询操作
     *
     * @param request 系统动作请求
     * @return 查询结果
     */
    @Override
    public Object query(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case PAGE -> gitRepositoryApplicationService.page(
                    binder.bindPage(request, GitRepositoryPageQuery.class));
            case DETAIL -> gitRepositoryApplicationService.getDetail(
                    GitRepositoryDetailQuery.builder().repoId(binder.requireId(request)).build());
            case LIST -> gitRepositoryApplicationService.listBranches(
                    RepositoryBranchListQuery.builder().repoId(binder.requireId(request)).build());
            case null, default -> throw binder.unsupported("Git 仓库查询", request.operation());
        };
    }

    /**
     * 处理Git 仓库写入操作
     *
     * @param request 系统动作请求
     * @return 写入结果
     */
    @Override
    public Object command(SystemActionRequest request) {
        ActionOperation op = ActionOperation.fromCode(request.operation());
        return switch (op) {
            case CREATE -> String.valueOf(gitRepositoryApplicationService.create(
                    binder.bind(request, CreateGitRepositoryCommand.class)));
            case UPDATE -> {
                UpdateGitRepositoryCommand command = binder.bindWithId(
                        request, UpdateGitRepositoryCommand.class, "repoId");
                gitRepositoryApplicationService.update(command);
                yield null;
            }
            case DELETE -> {
                gitRepositoryApplicationService.delete(DeleteGitRepositoryCommand.builder()
                        .repoId(binder.requireId(request)).build());
                yield null;
            }
            case SYNC_BRANCHES -> gitRepositoryApplicationService.syncBranches(
                    SyncRepositoryBranchesCommand.builder().repoId(binder.requireId(request)).build());
            case null, default -> throw binder.unsupported("Git 仓库操作", request.operation());
        };
    }
}
