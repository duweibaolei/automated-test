package com.dwl.service.system.application.handler.gitrepository;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.enums.system.CredentialType;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import com.dwl.service.system.application.command.gitrepository.CreateGitRepositoryCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.INVALID_AUTH_TYPE_MESSAGE;

/**
 * 创建 Git 仓库配置命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成创建 Git 仓库配置用例
 * 流程：校验认证方式 -> 聚合根工厂方法 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        创建 Git 仓库配置命令处理器
        
        应用层写操作处理器，负责编排领域对象完成创建 Git 仓库配置用例
        流程：校验认证方式 -> 聚合根工厂方法 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateGitRepositoryCommandHandler {

    private final GitRepositoryRepository gitRepositoryRepository;

    /**
     * 处理创建 Git 仓库配置命令
     *
     * @param command 创建 Git 仓库配置命令
     * @return 新仓库 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long handle(CreateGitRepositoryCommand command) {
        // 1. 校验认证方式合法性
        if (!CredentialType.exists(command.get(GitRepository::getCredentialType))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, INVALID_AUTH_TYPE_MESSAGE);
        }

        // 2. 工厂方法创建聚合根
        GitRepository gitRepository = GitRepository.create(
                command.get(GitRepository::getRepoName),
                command.get(GitRepository::getRepoUrl),
                command.get(GitRepository::getBranchDefault),
                command.get(GitRepository::getCredentialType),
                command.get(GitRepository::getCredentialKey));

        // 3. 仓储保存
        gitRepositoryRepository.save(gitRepository);
        log.info("Git 仓库已创建：id={}，repoName={}",
                gitRepository.getId(), gitRepository.getRepoName());
        return gitRepository.getId();
    }
}
