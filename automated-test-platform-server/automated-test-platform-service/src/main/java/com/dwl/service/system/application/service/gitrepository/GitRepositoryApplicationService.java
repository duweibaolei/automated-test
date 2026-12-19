package com.dwl.service.system.application.service.gitrepository;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.service.system.application.command.gitrepository.CreateGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.DeleteGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.SyncRepositoryBranchesCommand;
import com.dwl.service.system.application.command.gitrepository.UpdateGitRepositoryCommand;
import com.dwl.service.system.application.handler.gitrepository.*;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryDetailQuery;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryPageQuery;
import com.dwl.service.system.application.query.gitrepository.RepositoryBranchListQuery;
import com.dwl.service.system.application.vo.gitrepository.GitRepositoryVO;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchListVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.QUERY_REPO_BRANCHES_LOG;

/**
 * Git 仓库配置应用服务
 * <p>
 * 系统管理域 Git 仓库配置的应用服务入口，Controller 唯一依赖的对象
 * 负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
 * 写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
 *
 * @Author ByDWL
 */
@Schema(description = """
        Git 仓库配置应用服务
        
        系统管理域 Git 仓库配置的应用服务入口，Controller 唯一依赖的对象
        负责编排 CommandHandler 和 QueryHandler 完成用例，不包含业务规则
        写操作走 CommandHandler, 读操作走 QueryHandler, CQRS 隔离
        """)
@Slf4j
@Service
@RequiredArgsConstructor
public class GitRepositoryApplicationService implements ApplicationService {

    /* ============================================================
     *  命令处理器（写操作）
     * ============================================================ */
    private final CreateGitRepositoryCommandHandler createGitRepositoryCommandHandler;
    private final UpdateGitRepositoryCommandHandler updateGitRepositoryCommandHandler;
    private final DeleteGitRepositoryCommandHandler deleteGitRepositoryCommandHandler;
    private final SyncRepositoryBranchesCommandHandler syncRepositoryBranchesCommandHandler;

    /* ============================================================
     *  查询处理器（读操作）
     * ============================================================ */
    private final GitRepositoryPageQueryHandler gitRepositoryPageQueryHandler;
    private final GitRepositoryDetailQueryHandler gitRepositoryDetailQueryHandler;
    private final RepositoryBranchListQueryHandler repositoryBranchListQueryHandler;

    /* ================================================================
     * 写操作
     * ================================================================ */

    /**
     * 创建 Git 仓库配置
     *
     * @param command 创建 Git 仓库配置命令
     * @return 新仓库 ID
     */
    public Long create(CreateGitRepositoryCommand command) {
        log.info("创建 Git 仓库：repoName={}，credentialType={}",
                command.get(GitRepository::getRepoName), command.get(GitRepository::getCredentialType));
        return createGitRepositoryCommandHandler.handle(command);
    }

    /**
     * 更新 Git 仓库配置
     *
     * @param command 更新 Git 仓库配置命令
     */
    public void update(UpdateGitRepositoryCommand command) {
        log.info("更新 Git 仓库：repoId={}", command.getRepoId());
        updateGitRepositoryCommandHandler.handle(command);
    }

    /**
     * 删除 Git 仓库配置 (逻辑删除)
     *
     * @param command 删除 Git 仓库配置命令
     */
    public void delete(DeleteGitRepositoryCommand command) {
        log.info("删除 Git 仓库：repoId={}", command.getRepoId());
        deleteGitRepositoryCommandHandler.handle(command);
    }

    /**
     * 同步仓库远端分支到缓存
     *
     * @param command 同步仓库分支命令
     * @return 同步后的分支缓存视图
     */
    public RepositoryBranchListVO syncBranches(SyncRepositoryBranchesCommand command) {
        log.info("同步仓库分支：repoId={}", command.getRepoId());
        return syncRepositoryBranchesCommandHandler.handle(command);
    }

    /* ================================================================
     * 读操作
     * ================================================================ */

    /**
     * 查询 Git 仓库配置详情
     *
     * @param query Git 仓库配置详情查询
     * @return Git 仓库配置 VO
     */
    public GitRepositoryVO getDetail(GitRepositoryDetailQuery query) {
        log.info("查询 Git 仓库详情：repoId={}", query.getRepoId());
        return gitRepositoryDetailQueryHandler.handle(query);
    }

    /**
     * 分页查询 Git 仓库配置
     *
     * @param query Git 仓库配置分页查询
     * @return 分页结果
     */
    public PageResult<GitRepositoryVO> page(GitRepositoryPageQuery query) {
        log.info("分页查询 Git 仓库：repoName={}，status={}，pageNum={}，pageSize={}",
                query.getRepoName(), query.getStatus(), query.getPageNum(), query.getPageSize());
        return gitRepositoryPageQueryHandler.handle(query);
    }

    /**
     * 查询仓库分支缓存
     *
     * @param query 仓库分支缓存查询
     * @return 分支缓存视图
     */
    public RepositoryBranchListVO listBranches(RepositoryBranchListQuery query) {
        log.info(QUERY_REPO_BRANCHES_LOG, query.getRepoId());
        return repositoryBranchListQueryHandler.handle(query);
    }
}
