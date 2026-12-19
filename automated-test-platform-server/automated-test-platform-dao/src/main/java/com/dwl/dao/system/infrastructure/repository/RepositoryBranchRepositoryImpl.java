package com.dwl.dao.system.infrastructure.repository;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.dao.system.mapper.gitrepository.RepositoryBranchMapper;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import com.dwl.model.domain.system.repository.RepositoryBranchRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Git 仓库分支缓存仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 RepositoryBranchRepository 接口。
 *
 * @Author ByDWL
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@Schema(description = """
        Git 仓库分支缓存仓储实现
        
        基础设施层，实现领域层定义的 RepositoryBranchRepository 接口。
        """)
public class RepositoryBranchRepositoryImpl implements RepositoryBranchRepository {

    private final RepositoryBranchMapper repositoryBranchMapper;

    /**
     * 根据 ID 查找分支缓存行
     *
     * @param id 分支记录 ID
     * @return 分支缓存行，未找到返回 null
     */
    @Override
    public RepositoryBranch findById(Long id) {
        return repositoryBranchMapper.selectById(id);
    }

    /**
     * 保存分支缓存行（新增或更新）
     *
     * @param repositoryBranch 分支缓存行
     * @return 保存后的分支缓存行
     */
    @Override
    public RepositoryBranch save(RepositoryBranch repositoryBranch) {
        repositoryBranchMapper.insertOrUpdate(repositoryBranch);
        return repositoryBranch;
    }

    /**
     * 根据 ID 删除分支缓存行
     *
     * @param id 分支记录 ID
     */
    @Override
    public void deleteById(Long id) {
        repositoryBranchMapper.deleteById(id);
    }

    /**
     * 判断分支缓存行是否存在
     *
     * @param id 分支记录 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return Objects.nonNull(repositoryBranchMapper.selectById(id));
    }

    /**
     * 查询仓库缓存的分支
     *
     * @param repositoryId 仓库 ID
     * @return 分支列表，默认分支置首
     */
    @Override
    public List<RepositoryBranch> findByRepositoryId(Long repositoryId) {
        if (Objects.isNull(repositoryId)) {
            return List.of();
        }
        LambdaQueryWrapper<RepositoryBranch> wrapper = new LambdaQueryWrapper<RepositoryBranch>()
                .eq(RepositoryBranch::getRepositoryId, repositoryId)
                .orderByDesc(RepositoryBranch::getIsDefault)
                .orderByAsc(RepositoryBranch::getBranchName);
        return repositoryBranchMapper.selectList(wrapper);
    }

    /**
     * 查询仓库最近一次同步时间
     *
     * @param repositoryId 仓库 ID
     * @return 最近同步时间，无缓存时为空
     */
    @Override
    public Optional<LocalDateTime> findLatestSyncedAt(Long repositoryId) {
        return findByRepositoryId(repositoryId).stream()
                .map(RepositoryBranch::getSyncedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo);
    }

    /**
     * 按仓库整批替换分支缓存
     *
     * @param repositoryId 仓库 ID
     * @param branches     新的分支集合
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void replaceByRepositoryId(Long repositoryId, List<RepositoryBranch> branches) {
        repositoryBranchMapper.deleteByRepositoryIdPhysically(repositoryId);
        if (Objects.isNull(branches) || branches.isEmpty()) {
            log.info("已清除仓库分支缓存：repositoryId={}", repositoryId);
            return;
        }
        for (RepositoryBranch branch : branches) {
            branch.setRepositoryId(repositoryId);
            repositoryBranchMapper.insert(branch);
        }
        log.info("仓库分支缓存已替换：repositoryId={}, size={}",
                repositoryId, branches.size());
    }

}
