package com.dwl.dao.code_analysis.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.code_analysis.mapper.GitCommitMapper;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import com.dwl.model.domain.code_analysis.repository.GitCommitRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.dwl.common.constant.common.DaoConstant.LIMIT_ONE;

/**
 * Git 提交记录仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 GitCommitRepository 接口。
 * 基于 MyBatis-Plus Mapper 直接操作聚合根。
 *
 * @Author ByDWL
 */
@Schema(description = """
        Git 提交记录仓储实现
        
        基础设施层，实现领域层定义的 GitCommitRepository 接口。
        基于 MyBatis-Plus Mapper 直接操作聚合根。
        """)
@Slf4j
@Repository
@RequiredArgsConstructor
public class GitCommitRepositoryImpl implements GitCommitRepository {

    private final GitCommitMapper gitCommitMapper;

    /**
     * 根据 ID 查找提交记录
     *
     * @param id 提交记录 ID
     * @return 提交记录，未找到返回 null
     */
    @Override
    public GitCommit findById(Long id) {
        return gitCommitMapper.selectById(id);
    }

    /**
     * 保存提交记录（新增或更新）
     *
     * @param gitCommit 提交记录聚合根
     * @return 保存后的聚合根
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GitCommit save(GitCommit gitCommit) {
        gitCommitMapper.insertOrUpdate(gitCommit);
        return gitCommit;
    }

    /**
     * 根据 ID 删除提交记录（逻辑删除）
     *
     * @param id 提交记录 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        gitCommitMapper.deleteById(id);
    }

    /**
     * 判断提交记录是否存在
     *
     * @param id 提交记录 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return gitCommitMapper.exists(new LambdaQueryWrapper<GitCommit>().eq(GitCommit::getId, id));
    }

    /**
     * 根据仓库 ID 与提交哈希查找提交记录
     *
     * @param repoId     仓库 ID
     * @param commitHash 提交哈希
     * @return 提交记录，未找到则为空
     */
    @Override
    public Optional<GitCommit> findByRepoIdAndCommitHash(Long repoId, String commitHash) {
        LambdaQueryWrapper<GitCommit> wrapper = new LambdaQueryWrapper<GitCommit>()
                .eq(GitCommit::getRepoId, repoId)
                .eq(GitCommit::getCommitHash, commitHash);
        return Optional.ofNullable(gitCommitMapper.selectOne(wrapper));
    }

    /**
     * 判断仓库下指定提交哈希是否已存在
     *
     * @param repoId     仓库 ID
     * @param commitHash 提交哈希
     * @return 存在返回 true
     */
    @Override
    public boolean existsByRepoIdAndCommitHash(Long repoId, String commitHash) {
        LambdaQueryWrapper<GitCommit> wrapper = new LambdaQueryWrapper<GitCommit>()
                .eq(GitCommit::getRepoId, repoId)
                .eq(GitCommit::getCommitHash, commitHash);
        return gitCommitMapper.exists(wrapper);
    }

    /**
     * 查找仓库指定分支上最近一次已记录的提交
     * <p>
     * 按主键倒序取一条：雪花 ID 随写入时间递增，等价于「本次推送之前最后一次处理的提交」。
     *
     * @param repoId 仓库 ID
     * @param branch 分支名
     * @return 最近一次提交，不存在则为空
     */
    @Override
    public Optional<GitCommit> findLatestByRepoIdAndBranch(Long repoId, String branch) {
        LambdaQueryWrapper<GitCommit> wrapper = new LambdaQueryWrapper<GitCommit>()
                .eq(GitCommit::getRepoId, repoId)
                .eq(GitCommit::getBranch, branch)
                .orderByDesc(GitCommit::getId)
                .last(LIMIT_ONE);
        return Optional.ofNullable(gitCommitMapper.selectOne(wrapper));
    }

    /**
     * 查询仓库已入库的提交分支列表
     *
     * @param repoId 仓库 ID
     * @return 去重并按名称升序排列的分支名
     */
    @Override
    public List<String> findBranches(Long repoId) {
        LambdaQueryWrapper<GitCommit> wrapper = new LambdaQueryWrapper<GitCommit>()
                .select(GitCommit::getBranch)
                .eq(GitCommit::getRepoId, repoId)
                .isNotNull(GitCommit::getBranch)
                .groupBy(GitCommit::getBranch)
                .orderByAsc(GitCommit::getBranch);
        return gitCommitMapper.selectList(wrapper).stream()
                .map(GitCommit::getBranch)
                .filter(branch -> Objects.nonNull(branch) && !branch.isBlank())
                .toList();
    }
}
