package com.dwl.service.system.application.handler.gitrepository;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.model.domain.system.repository.GitRepositoryRepository;
import com.dwl.service.system.application.command.gitrepository.DeleteGitRepositoryCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 删除 Git 仓库配置命令处理器
 * <p>
 * 应用层写操作处理器，负责编排领域对象完成删除 Git 仓库配置用例
 * 流程：加载聚合根 -> 聚合根逻辑删除 -> 仓储保存
 * 注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
 *
 * @Author ByDWL
 */
@Schema(description = """
        删除 Git 仓库配置命令处理器
        
        应用层写操作处理器，负责编排领域对象完成删除 Git 仓库配置用例
        流程：加载聚合根 -> 聚合根逻辑删除 -> 仓储保存
        注意：业务规则在聚合根内，Handler 只做编排，不写业务逻辑
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteGitRepositoryCommandHandler {

    private final GitRepositoryRepository gitRepositoryRepository;

    /**
     * 处理删除 Git 仓库配置命令 (逻辑删除)
     *
     * @param command 删除 Git 仓库配置命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(DeleteGitRepositoryCommand command) {
        // 1. 加载聚合根
        GitRepository gitRepository = gitRepositoryRepository.findById(command.getRepoId());
        if (Objects.isNull(gitRepository)) {
            throw new BusinessException(ErrorCode.GIT_REPOSITORY_NOT_FOUND);
        }

        /* 2. 委托仓储执行逻辑删除
         * 说明：全局 logic-delete-field 会把 is_delete 排除出 updateById，聚合根 delete() 后
         * save() 不会真正落库，因此这里必须走 deleteById */
        gitRepositoryRepository.deleteById(command.getRepoId());
        log.info("Git 仓库已删除：id={}，repoName={}",
                gitRepository.getId(), gitRepository.getRepoName());
    }
}
