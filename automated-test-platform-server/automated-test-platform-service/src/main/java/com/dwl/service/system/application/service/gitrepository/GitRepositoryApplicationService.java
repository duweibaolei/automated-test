package com.dwl.service.system.application.service.gitrepository;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.system.application.command.gitrepository.CreateGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.DeleteGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.SyncRepositoryBranchesCommand;
import com.dwl.service.system.application.command.gitrepository.UpdateGitRepositoryCommand;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryDetailQuery;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryPageQuery;
import com.dwl.service.system.application.query.gitrepository.RepositoryBranchListQuery;
import com.dwl.service.system.application.vo.gitrepository.GitRepositoryVO;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchListVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Git 仓库配置应用服务
 * <p>
 * 系统管理域 Git 仓库配置的应用服务入口，Controller 唯一依赖的对象；写操作委托
 * {@link GitRepositoryCommandService}，读操作委托 {@link GitRepositoryQueryService}
 *
 * @Author ByDWL
 */
@Schema(description = """
        Git 仓库配置应用服务
        
        系统管理域 Git 仓库配置的应用服务入口，Controller 唯一依赖的对象；写操作委托 GitRepositoryCommandService，读操作委托 GitRepositoryQueryService
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class GitRepositoryApplicationService implements ApplicationService {

    /** 协作依赖：{@link GitRepositoryCommandService} */
    private final GitRepositoryCommandService gitRepositoryCommandService;
    /** 协作依赖：{@link GitRepositoryQueryService} */
    private final GitRepositoryQueryService gitRepositoryQueryService;

    /**
     * 创建 Git 仓库配置
     *
     * @param command 创建 Git 仓库配置命令
     * @return 新仓库 ID
     */
    public Long create(CreateGitRepositoryCommand command) {
        return gitRepositoryCommandService.create(command);
    }

    /**
     * 更新 Git 仓库配置
     *
     * @param command 更新 Git 仓库配置命令
     */
    public void update(UpdateGitRepositoryCommand command) {
        gitRepositoryCommandService.update(command);
    }

    /**
     * 删除 Git 仓库配置 (逻辑删除)
     *
     * @param command 删除 Git 仓库配置命令
     */
    public void delete(DeleteGitRepositoryCommand command) {
        gitRepositoryCommandService.delete(command);
    }

    /**
     * 同步仓库远端分支到缓存
     *
     * @param command 同步仓库分支命令
     * @return 同步后的分支缓存视图
     */
    public RepositoryBranchListVO syncBranches(SyncRepositoryBranchesCommand command) {
        return gitRepositoryCommandService.syncBranches(command);
    }

    /**
     * 查询 Git 仓库配置详情
     *
     * @param query Git 仓库配置详情查询
     * @return Git 仓库配置 VO
     */
    public GitRepositoryVO getDetail(GitRepositoryDetailQuery query) {
        return gitRepositoryQueryService.getDetail(query);
    }

    /**
     * 分页查询 Git 仓库配置
     *
     * @param query Git 仓库配置分页查询
     * @return 分页结果
     */
    public PageResult<GitRepositoryVO> page(GitRepositoryPageQuery query) {
        return gitRepositoryQueryService.page(query);
    }

    /**
     * 查询仓库分支缓存
     *
     * @param query 仓库分支缓存查询
     * @return 分支缓存视图
     */
    public RepositoryBranchListVO listBranches(RepositoryBranchListQuery query) {
        return gitRepositoryQueryService.listBranches(query);
    }
}