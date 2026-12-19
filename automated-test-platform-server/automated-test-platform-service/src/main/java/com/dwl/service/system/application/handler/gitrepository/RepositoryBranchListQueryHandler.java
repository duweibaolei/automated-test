package com.dwl.service.system.application.handler.gitrepository;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import com.dwl.model.domain.system.repository.RepositoryBranchRepository;
import com.dwl.service.system.application.query.gitrepository.RepositoryBranchListQuery;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchListVO;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 仓库分支缓存查询处理器
 * <p>
 * CQRS 读操作处理器，直接读取缓存表组装 VO;
 * 缓存超过 24 小时或从未同步时标记 stale, 由前端决定是否提示刷新
 *
 * @Author ByDWL
 */
@Schema(description = """
        仓库分支缓存查询处理器
        
        CQRS 读操作处理器，直接读取缓存表组装 VO;
        缓存超过 24 小时或从未同步时标记 stale, 由前端决定是否提示刷新
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class RepositoryBranchListQueryHandler {

    /**
     * 缓存有效期（小时）
     */
    private static final long BRANCH_CACHE_TTL_HOURS = 24L;

    private final GitRepositoryRepository gitRepositoryRepository;
    private final RepositoryBranchRepository repositoryBranchRepository;

    /**
     * 处理仓库分支缓存查询
     *
     * @param query 仓库分支缓存查询
     * @return 分支缓存视图
     */
    public RepositoryBranchListVO handle(RepositoryBranchListQuery query) {
        Long repoId = query.getRepoId();
        if (Objects.isNull(gitRepositoryRepository.findById(repoId))) {
            throw new BusinessException(ErrorCode.GIT_REPOSITORY_NOT_FOUND);
        }

        List<RepositoryBranch> branches = repositoryBranchRepository.findByRepositoryId(repoId);
        List<RepositoryBranchVO> branchViews = new ArrayList<>(branches.size());
        LocalDateTime syncedAt = null;
        for (RepositoryBranch branch : branches) {
            branchViews.add(RepositoryBranchVO.from(branch));
            if (Objects.nonNull(branch.getSyncedAt())
                    && (Objects.isNull(syncedAt) || branch.getSyncedAt().isAfter(syncedAt))) {
                syncedAt = branch.getSyncedAt();
            }
        }

        boolean stale = Objects.isNull(syncedAt)
                || syncedAt.isBefore(LocalDateTime.now().minusHours(BRANCH_CACHE_TTL_HOURS));
        log.debug("已查询仓库分支：repoId={}，size={}，stale={}",
                repoId, branchViews.size(), stale);

        return RepositoryBranchListVO.builder()
                .branches(branchViews)
                .syncedAt(syncedAt)
                .stale(stale)
                .build();
    }
}
