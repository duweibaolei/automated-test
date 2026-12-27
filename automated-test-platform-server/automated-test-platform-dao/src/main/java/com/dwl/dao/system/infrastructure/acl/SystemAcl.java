package com.dwl.dao.system.infrastructure.acl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.EnableStatus;
import com.dwl.dao.common.crypto.EnvVariableCipher;
import com.dwl.dao.system.mapper.gitrepository.GitRepositoryMapper;
import com.dwl.dao.system.mapper.gitrepository.RepositoryBranchMapper;
import com.dwl.model.domain.code_analysis.port.GitRepositoryBranchInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfo;
import com.dwl.model.domain.code_analysis.port.GitRepositoryInfoPort;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 系统管理域防腐层
 * <p>
 * 供其他限界上下文调用系统管理域的适配器
 * 防腐层的作用：将外部域的模型转换成系统管理域的模型，外部域变更时只需要修改 ACL，不影响系统管理域的领域逻辑。
 *
 * @Author ByDWL
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SystemAcl implements GitRepositoryInfoPort {

    /** 协作依赖：{@link GitRepositoryMapper} */
    private final GitRepositoryMapper gitRepositoryMapper;
    /** 协作依赖：{@link RepositoryBranchMapper} */
    private final RepositoryBranchMapper repositoryBranchMapper;

    /**
     * 凭证加解密器，用于把库内密文还原为下游可用的明文
     */
    private final EnvVariableCipher envVariableCipher;

    /**
     * 查询仓库配置信息 (实现代码分析域端口)
     * <p>
     * 只返回分析链路需要的字段，密钥字段仅随调用参数传递，不记录日志
     *
     * @param repoId 仓库 ID
     * @return 仓库信息，不存在时为空
     */
    @Override
    public Optional<GitRepositoryInfo> findRepoInfo(Long repoId) {
        if (Objects.isNull(repoId)) {
            return Optional.empty();
        }
        GitRepository repository = gitRepositoryMapper.selectById(repoId);
        if (Objects.isNull(repository)) {
            return Optional.empty();
        }
        return Optional.of(toRepoInfo(repository));
    }

    /**
     * 查询全部已启用仓库配置信息 (实现代码分析域端口)
     * <p>
     * 与系统管理域启用过滤口径一致：仅返回启用状态且未逻辑删除的仓库，按创建时间倒序
     *
     * @return 已启用仓库信息列表
     */
    @Override
    public List<GitRepositoryInfo> findEnabledRepoInfos() {
        LambdaQueryWrapper<GitRepository> wrapper = new LambdaQueryWrapper<GitRepository>()
                .eq(GitRepository::getStatus, EnableStatus.ENABLED.getValue())
                .orderByDesc(GitRepository::getCreatedAt);
        return gitRepositoryMapper.selectList(wrapper).stream()
                .filter(Objects::nonNull)
                .map(this::toRepoInfo)
                .toList();
    }

    /**
     * 聚合根转换为分析域仓库信息快照
     *
     * @param repository 系统管理域仓库聚合根
     * @return 仓库信息快照，密钥字段已还原为明文
     */
    private GitRepositoryInfo toRepoInfo(GitRepository repository) {
        return new GitRepositoryInfo(
                repository.getId(),
                repository.getRepoUrl(),
                repository.getBranchDefault(),
                repository.getCredentialType(),
                envVariableCipher.decrypt(repository.getCredentialKey()),
                repository.getWebhookSecret());
    }

    /**
     * 批量查询仓库名称 (实现代码分析域端口)
     *
     * @param repoIds 仓库 ID 集合
     * @return 仓库 ID 到仓库名称的映射
     */
    @Override
    public Map<Long, String> findRepoNames(Collection<Long> repoIds) {
        if (Objects.isNull(repoIds) || repoIds.isEmpty()) {
            return Map.of();
        }
        List<GitRepository> repositories = gitRepositoryMapper.selectByIds(repoIds);
        Map<Long, String> names = new HashMap<>();
        for (GitRepository repository : repositories) {
            if (Objects.nonNull(repository) && Objects.nonNull(repository.getId())
                    && Objects.nonNull(repository.getRepoName())) {
                names.put(repository.getId(), repository.getRepoName());
            }
        }
        return names;
    }

    /**
     * 查询仓库分支缓存 (实现代码分析域端口)
     * <p>
     * 只返回分支名与同步时间，不暴露分支聚合根；
     * 缓存为空时返回空 Optional, 由调用方回退到提交派生分支
     *
     * @param repoId 仓库 ID
     * @return 分支缓存快照，无缓存时为空
     */
    @Override
    public Optional<GitRepositoryBranchInfo> findBranchInfo(Long repoId) {
        if (Objects.isNull(repoId)) {
            return Optional.empty();
        }
        LambdaQueryWrapper<RepositoryBranch> wrapper = new LambdaQueryWrapper<RepositoryBranch>()
                .eq(RepositoryBranch::getRepositoryId, repoId)
                .orderByDesc(RepositoryBranch::getIsDefault)
                .orderByAsc(RepositoryBranch::getBranchName);
        List<RepositoryBranch> rows = repositoryBranchMapper.selectList(wrapper);
        if (rows.isEmpty()) {
            return Optional.empty();
        }

        List<String> branchNames = new ArrayList<>(rows.size());
        LocalDateTime syncedAt = null;
        for (RepositoryBranch row : rows) {
            if (Objects.nonNull(row.getBranchName()) && !row.getBranchName().isBlank()) {
                branchNames.add(row.getBranchName());
            }
            if (Objects.nonNull(row.getSyncedAt())
                    && (Objects.isNull(syncedAt) || row.getSyncedAt().isAfter(syncedAt))) {
                syncedAt = row.getSyncedAt();
            }
        }
        if (branchNames.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new GitRepositoryBranchInfo(List.copyOf(branchNames), syncedAt));
    }

}