package com.dwl.model.domain.code_analysis.repository;

import com.dwl.common.ddd.Repository;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Optional;

/**
 * Git 提交记录仓储接口
 * <p>
 * 定义在领域层，实现在基础设施层
 *
 * @Author ByDWL
 */
@Schema(description = """
        Git 提交记录仓储接口
        
        定义在领域层，实现在基础设施层
        """)
public interface GitCommitRepository extends Repository<GitCommit, Long> {

    /**
     * 根据仓库 ID 与提交哈希查找提交记录
     *
     * @param repoId     仓库 ID
     * @param commitHash 提交哈希
     * @return 提交记录，未找到则为空
     */
    Optional<GitCommit> findByRepoIdAndCommitHash(Long repoId, String commitHash);

    /**
     * 判断仓库下指定提交哈希是否已存在
     * <p>
     * Webhook 幂等判定的依据，对应唯一索引 uk_repo_hash
     *
     * @param repoId     仓库 ID
     * @param commitHash 提交哈希
     * @return 存在返回 true
     */
    boolean existsByRepoIdAndCommitHash(Long repoId, String commitHash);

    /**
     * 查找仓库指定分支上最近一次已记录的提交
     * <p>
     * Webhook 路径据此补齐引擎 ComputeDiff 需要的起始提交：取本次推送之前最近记录的提交
     *
     * @param repoId 仓库 ID
     * @param branch 分支名
     * @return 最近一次提交，不存在则为空
     */
    Optional<GitCommit> findLatestByRepoIdAndBranch(Long repoId, String branch);

    /**
     * 查询仓库已入库的提交分支列表
     * <p>
     * 仅返回已入库提交涉及的分支，未推送或未采集的远端分支不在此列
     *
     * @param repoId 仓库 ID
     * @return 去重并按名称升序排列的分支名
     */
    List<String> findBranches(Long repoId);
}
