package com.dwl.service.system.application.service.gitrepository;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.service.system.application.command.gitrepository.CreateGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.DeleteGitRepositoryCommand;
import com.dwl.service.system.application.command.gitrepository.SyncRepositoryBranchesCommand;
import com.dwl.service.system.application.command.gitrepository.UpdateGitRepositoryCommand;
import com.dwl.service.system.application.handler.gitrepository.command.CreateGitRepositoryCommandHandler;
import com.dwl.service.system.application.handler.gitrepository.command.DeleteGitRepositoryCommandHandler;
import com.dwl.service.system.application.handler.gitrepository.command.SyncRepositoryBranchesCommandHandler;
import com.dwl.service.system.application.handler.gitrepository.command.UpdateGitRepositoryCommandHandler;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchListVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Git 仓库配置写操作应用服务
 * <p>
 * 负责仓库创建、更新、删除与分支同步的 CommandHandler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        Git 仓库配置写操作应用服务
        
        负责仓库创建、更新、删除与分支同步的 CommandHandler 编排，不包含业务规则
        """)
public class GitRepositoryCommandService implements ApplicationService {

    /** 协作依赖：{@link CreateGitRepositoryCommandHandler} */
    private final CreateGitRepositoryCommandHandler createGitRepositoryCommandHandler;
    /** 协作依赖：{@link UpdateGitRepositoryCommandHandler} */
    private final UpdateGitRepositoryCommandHandler updateGitRepositoryCommandHandler;
    /** 协作依赖：{@link DeleteGitRepositoryCommandHandler} */
    private final DeleteGitRepositoryCommandHandler deleteGitRepositoryCommandHandler;
    /** 协作依赖：{@link SyncRepositoryBranchesCommandHandler} */
    private final SyncRepositoryBranchesCommandHandler syncRepositoryBranchesCommandHandler;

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
}