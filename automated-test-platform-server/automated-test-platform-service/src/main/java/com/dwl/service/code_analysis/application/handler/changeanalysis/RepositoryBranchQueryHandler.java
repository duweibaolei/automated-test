package com.dwl.service.code_analysis.application.handler.changeanalysis;

import com.dwl.common.exception.code_analysis.CodeAnalysisException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.code_analysis.port.GitRepositoryBranchInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.model.domain.code_analysis.repository.GitCommitRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 仓库分支列表查询处理器
 * <p>
 * CQRS 读操作处理器，优先读取系统域同步的分支缓存；
 * 缓存为空时回退到「仓库默认分支 + 已入库提交涉及的分支」，默认分支置首，
 * 两种路径都不实时访问远端仓库
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = """
        仓库分支列表查询处理器
        
        CQRS 读操作处理器，优先读取系统域同步的分支缓存；缓存为空时回退到「仓库默认分支 + 已入库提交涉及的分支」，默认分支置首，两种路径都不实时访问远端仓库
        """)
public class RepositoryBranchQueryHandler {

    private final GitCommitRepository gitCommitRepository;
    private final GitRepositoryInfoPort gitRepositoryInfoPort;

    /**
     * 查询仓库分支列表
     *
     * @param repoId 仓库 ID
     * @return 去重后的分支名，默认分支置首
     */
    public List<String> handle(Long repoId) {
        GitRepositoryInfo repositoryInfo = gitRepositoryInfoPort.findRepoInfo(repoId)
                .orElseThrow(() -> CodeAnalysisException.repositoryNotFound(repoId));

        Optional<GitRepositoryBranchInfo> branchInfo = gitRepositoryInfoPort.findBranchInfo(repoId);
        if (branchInfo.isPresent() && !branchInfo.get().branchNames().isEmpty()) {
            log.debug("从缓存查询仓库分支列表：repoId={}，size={}",
                    repoId, branchInfo.get().branchNames().size());
            return branchInfo.get().branchNames();
        }

        Set<String> branches = new LinkedHashSet<>();
        if (StringUtils.isNotNull(repositoryInfo.branchDefault())) {
            branches.add(repositoryInfo.branchDefault().trim());
        }
        branches.addAll(gitCommitRepository.findBranches(repoId));

        log.debug("从提交记录查询仓库分支列表：repoId={}，size={}",
                repoId, branches.size());
        return new ArrayList<>(branches);
    }
}
