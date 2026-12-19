package com.dwl.service.system.application.handler.gitrepository;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.system.CredentialType;
import com.dwl.common.exception.BusinessException;
import com.dwl.common.util.StringUtils;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import com.dwl.service.system.application.command.gitrepository.UpdateGitRepositoryCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.INVALID_AUTH_TYPE_MESSAGE;

/**
 * 更新 Git 仓库配置命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成更新 Git 仓库配置用例
 * 流程：加载聚合根 -> 调用聚合根 update()/updateCredential()/configureWebhook()/enable()/disable() -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        更新 Git 仓库配置命令处理器
        
        应用层写操作处理器，负责编排领域对象完成更新 Git 仓库配置用例
        流程：加载聚合根 -> 调用聚合根 update()/updateCredential()/configureWebhook()/enable()/disable() -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateGitRepositoryCommandHandler {

    private final GitRepositoryRepository gitRepositoryRepository;

    /**
     * 处理更新 Git 仓库配置命令
     *
     * @param command 更新 Git 仓库配置命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(UpdateGitRepositoryCommand command) {
        // 1. 加载聚合根
        GitRepository gitRepository = gitRepositoryRepository.findById(command.getRepoId());
        if (Objects.isNull(gitRepository)) {
            throw new BusinessException(ErrorCode.GIT_REPOSITORY_NOT_FOUND);
        }

        // 2. 调用聚合根方法更新基础信息 (部分更新：未传字段保留原值)
        gitRepository.update(
                Objects.nonNull(command.get(GitRepository::getRepoName))
                        ? command.get(GitRepository::getRepoName) : gitRepository.getRepoName(),
                Objects.nonNull(command.get(GitRepository::getRepoUrl))
                        ? command.get(GitRepository::getRepoUrl) : gitRepository.getRepoUrl(),
                Objects.nonNull(command.get(GitRepository::getBranchDefault))
                        ? command.get(GitRepository::getBranchDefault) : gitRepository.getBranchDefault());

        // 3. 认证信息：认证方式有文本时校验并更新，认证密钥为空则保留原值
        if (StringUtils.isNotNull(command.get(GitRepository::getCredentialType))) {
            if (!CredentialType.exists(command.get(GitRepository::getCredentialType))) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, INVALID_AUTH_TYPE_MESSAGE);
            }
            String credentialKey = StringUtils.isNotNull(command.get(GitRepository::getCredentialKey))
                    ? command.get(GitRepository::getCredentialKey) : gitRepository.getCredentialKey();
            gitRepository.updateCredential(command.get(GitRepository::getCredentialType), credentialKey);
        }

        // 4. Webhook 地址非 null 时配置 Webhook
        if (Objects.nonNull(command.get(GitRepository::getWebhookUrl))) {
            gitRepository.configureWebhook(command.get(GitRepository::getWebhookUrl),
                    command.get(GitRepository::getWebhookSecret));
        }

        // 5. 状态非 null 时启用/禁用 (规则与幂等由聚合根保证)
        gitRepository.changeStatus(command.get(GitRepository::getStatus));

        // 6. 仓储保存
        gitRepositoryRepository.save(gitRepository);
        log.info("Git 仓库已更新：id={}，repoName={}，status={}",
                gitRepository.getId(), gitRepository.getRepoName(), gitRepository.getStatus());
    }
}
