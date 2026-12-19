package com.dwl.service.system.application.handler.gitrepository;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.grpc.client.exception.EngineCallFailedException;
import com.dwl.grpc.client.exception.EngineNotImplementedException;
import com.dwl.grpc.client.exception.EngineUnavailableException;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import com.dwl.model.domain.system.port.RepositoryBranchRemotePort;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import com.dwl.model.domain.system.repository.RepositoryBranchRepository;
import com.dwl.service.system.application.command.gitrepository.SyncRepositoryBranchesCommand;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchListVO;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 同步仓库分支命令处理器
 * <p>
 * 应用层写操作处理器，流程：校验仓库 -> 调用引擎枚举远端分支 -> 整批替换缓存；
 * 引擎失败时不改动已有缓存，避免用失败结果覆盖上一次成功数据
 *
 * @Author ByDWL
 */
@Schema(description = """
        同步仓库分支命令处理器
        
        应用层写操作处理器，流程：校验仓库 -> 调用引擎枚举远端分支 -> 整批替换缓存；引擎失败时不改动已有缓存，避免用失败结果覆盖上一次成功数据
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class SyncRepositoryBranchesCommandHandler {

    private final GitRepositoryRepository gitRepositoryRepository;
    private final RepositoryBranchRepository repositoryBranchRepository;
    private final RepositoryBranchRemotePort repositoryBranchRemotePort;

    /**
     * 处理同步仓库分支命令
     * <p>
     * 远端分支为空时同样整批替换（清空缓存），表示远端仓库确实没有分支；
     * 整批替换在同一个事务内执行，删除与写入保持原子
     *
     * @param command 同步仓库分支命令
     * @return 同步后的分支缓存视图
     */
    @Transactional(rollbackFor = Exception.class)
    public RepositoryBranchListVO handle(SyncRepositoryBranchesCommand command) {
        Long repoId = command.getRepoId();

        // 1. 仓库存在性校验
        GitRepository repository = gitRepositoryRepository.findById(repoId);
        if (Objects.isNull(repository)) {
            throw new BusinessException(ErrorCode.GIT_REPOSITORY_NOT_FOUND);
        }

        // 2. 调用引擎枚举远端分支；引擎失败转业务异常并保留已有缓存，不让失败结果覆盖上次成功数据
        List<RepositoryBranchRemotePort.RemoteBranch> remoteBranches;
        try {
            remoteBranches = repositoryBranchRemotePort.listBranches(repoId, repository.getRepoUrl(),
                    repository.getCredentialType(), repository.getCredentialKey());
        } catch (EngineNotImplementedException | EngineCallFailedException | EngineUnavailableException exception) {
            log.error("同步仓库分支失败，保留已有缓存：repoId={}，reason={}",
                    repoId, exception.getMessage());
            throw new BusinessException(ErrorCode.GIT_REPOSITORY_BRANCH_SYNC_FAILED, exception.getMessage());
        }

        // 3. 组装分支缓存聚合根并整批物理替换，同步时间统一取本次调用时刻
        LocalDateTime syncedAt = LocalDateTime.now();
        List<RepositoryBranch> branches = new ArrayList<>(remoteBranches.size());
        for (RepositoryBranchRemotePort.RemoteBranch remoteBranch : remoteBranches) {
            branches.add(RepositoryBranch.builder()
                    .repositoryId(repoId)
                    .branchName(remoteBranch.name())
                    .isDefault(remoteBranch.defaultBranch() ? 1 : 0)
                    .syncedAt(syncedAt)
                    .build());
        }
        repositoryBranchRepository.replaceByRepositoryId(repoId, branches);

        // 4. 组装返回视图：刚刚同步完成，缓存必然新鲜
        List<RepositoryBranchVO> branchViews = new ArrayList<>(branches.size());
        for (RepositoryBranch branch : branches) {
            branchViews.add(RepositoryBranchVO.from(branch));
        }
        log.info("仓库分支同步完成：repoId={}，size={}", repoId, branchViews.size());
        return RepositoryBranchListVO.builder()
                .branches(branchViews)
                .syncedAt(syncedAt)
                .stale(false)
                .build();
    }
}
