package com.dwl.service.system.application.handler.gitrepository;

import com.dwl.common.enums.ErrorCode;
import com.dwl.common.exception.BusinessException;
import com.dwl.dao.system.mapper.gitrepository.GitRepositoryMapper;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryDetailQuery;
import com.dwl.service.system.application.vo.gitrepository.GitRepositoryVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Git 仓库配置详情查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 *
 * @Author ByDWL
 */
@Schema(description = """
        Git 仓库配置详情查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class GitRepositoryDetailQueryHandler {

    private final GitRepositoryMapper gitRepositoryMapper;

    /**
     * 处理 Git 仓库配置详情查询
     *
     * @param query Git 仓库配置详情查询
     * @return Git 仓库配置 VO
     */
    public GitRepositoryVO handle(GitRepositoryDetailQuery query) {
        GitRepository gitRepository = gitRepositoryMapper.selectById(query.getRepoId());
        if (Objects.isNull(gitRepository)) {
            throw new BusinessException(ErrorCode.GIT_REPOSITORY_NOT_FOUND);
        }

        return GitRepositoryVO.from(gitRepository);
    }
}
