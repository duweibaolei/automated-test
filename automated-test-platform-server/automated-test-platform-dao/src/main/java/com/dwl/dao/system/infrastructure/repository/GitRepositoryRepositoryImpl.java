package com.dwl.dao.system.infrastructure.repository;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.enums.EnableStatus;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.common.crypto.EnvVariableCipher;
import com.dwl.dao.system.mapper.gitrepository.GitRepositoryMapper;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * Git 仓库配置仓储实现
 * <p>
 * 基础设施层，实现领域层定义的 GitRepositoryRepository 接口。
 *
 * @Author ByDWL
 */
@Repository
@RequiredArgsConstructor
@Schema(description = """
        Git 仓库配置仓储实现
        
        基础设施层，实现领域层定义的 GitRepositoryRepository 接口。
        """)
public class GitRepositoryRepositoryImpl implements GitRepositoryRepository {

    private final GitRepositoryMapper gitRepositoryMapper;

    /**
     * 凭证加解密器
     */
    private final EnvVariableCipher envVariableCipher;

    /**
     * 根据 ID 查找 Git 仓库配置
     *
     * @param id 仓库 ID
     * @return Git 仓库配置，未找到返回 null
     */
    @Override
    public GitRepository findById(Long id) {
        return decryptCredential(gitRepositoryMapper.selectById(id));
    }

    /**
     * 保存 Git 仓库配置（新增或更新）
     *
     * @param gitRepository Git 仓库配置聚合根
     * @return 保存后的聚合根
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GitRepository save(GitRepository gitRepository) {
        // 凭证加密后落库，保存后恢复聚合根内的明文，避免调用方感知密文
        String plainKey = gitRepository.getCredentialKey();
        encryptCredential(gitRepository);
        try {
            gitRepositoryMapper.insertOrUpdate(gitRepository);
        } finally {
            gitRepository.setCredentialKey(plainKey);
        }
        return gitRepository;
    }

    /**
     * 删除 Git 仓库配置（逻辑删除）
     *
     * @param id 仓库 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        // 全局逻辑删除配置会自动追加 is_delete=0 条件，等价于手写 update
        gitRepositoryMapper.deleteById(id);
    }

    /**
     * 判断 Git 仓库配置是否存在
     *
     * @param id 仓库 ID
     * @return 存在返回 true
     */
    @Override
    public boolean existsById(Long id) {
        return Objects.nonNull(gitRepositoryMapper.selectById(id));
    }

    /**
     * 查询全部 Git 仓库配置（按创建时间倒序）
     *
     * @return Git 仓库配置列表
     */
    @Override
    public List<GitRepository> findAll() {
        LambdaQueryWrapper<GitRepository> wrapper = new LambdaQueryWrapper<GitRepository>()
                .orderByDesc(GitRepository::getCreatedAt);
        return gitRepositoryMapper.selectList(wrapper).stream()
                .map(this::decryptCredential)
                .toList();
    }

    /**
     * 查询全部已启用的 Git 仓库
     *
     * @return 启用中的 Git 仓库列表
     */
    @Override
    public List<GitRepository> findAllEnabled() {
        LambdaQueryWrapper<GitRepository> wrapper = new LambdaQueryWrapper<GitRepository>()
                .eq(GitRepository::getStatus, EnableStatus.ENABLED.getValue())
                .orderByDesc(GitRepository::getCreatedAt);
        return gitRepositoryMapper.selectList(wrapper).stream()
                .map(this::decryptCredential)
                .toList();
    }

    /**
     * 加密聚合根中的凭证字段
     *
     * @param gitRepository 仓库配置
     */
    private void encryptCredential(GitRepository gitRepository) {
        String credentialKey = gitRepository.getCredentialKey();
        // 空值或已是密文则跳过，避免重复加密
        if (StringUtils.isNullOrEmpty(credentialKey) || envVariableCipher.isEncrypted(credentialKey)) {
            return;
        }
        gitRepository.setCredentialKey(envVariableCipher.encrypt(credentialKey));
    }

    /**
     * 解密聚合根中的凭证字段
     *
     * @param gitRepository 仓库配置，可为 null
     * @return 解密后的仓库配置
     */
    private GitRepository decryptCredential(GitRepository gitRepository) {
        if (Objects.nonNull(gitRepository) && StringUtils.isNotNull(gitRepository.getCredentialKey())) {
            gitRepository.setCredentialKey(
                    envVariableCipher.decrypt(gitRepository.getCredentialKey()));
        }
        return gitRepository;
    }

}
