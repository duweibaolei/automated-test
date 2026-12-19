package com.dwl.model.domain.system.repository;


import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 代码仓库分支缓存仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层 RepositoryBranchRepositoryImpl，
 * 仓储只操作 RepositoryBranch 聚合根（远程分支的本地缓存）。
 *
 * @Author ByDWL
 */
@Schema(description = """
        代码仓库分支缓存仓储接口
        
        定义在领域层，实现在基础设施层 RepositoryBranchRepositoryImpl，
        仓储只操作 RepositoryBranch 聚合根（远程分支的本地缓存）。
        """)
public interface RepositoryBranchRepository extends Repository<RepositoryBranch, Long> {

    /**
     * 查询指定代码仓库下缓存的全部分支
     *
     * @param repositoryId 代码仓库 ID
     * @return 分支缓存聚合根列表
     */
    List<RepositoryBranch> findByRepositoryId(Long repositoryId);

    /**
     * 查询仓库最近一次同步时间
     *
     * @param repositoryId 仓库 ID
     * @return 最近同步时间，无缓存时为空
     */
    Optional<LocalDateTime> findLatestSyncedAt(Long repositoryId);

    /**
     * 按仓库整批替换分支缓存
     *
     * @param repositoryId 仓库 ID
     * @param branches     新的分支集合
     */
    void replaceByRepositoryId(Long repositoryId, List<RepositoryBranch> branches);
}
