package com.dwl.service.system.application.handler.gitrepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dwl.common.page.PageQueryExecutor;
import com.dwl.common.result.PageResult;
import com.dwl.common.util.StringUtils;
import com.dwl.dao.system.mapper.gitrepository.GitRepositoryMapper;
import com.dwl.model.domain.system.aggregate.GitRepository;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryPageQuery;
import com.dwl.service.system.application.vo.gitrepository.GitRepositoryVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Git 仓库配置分页查询处理器
 * <p>
 * CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
 * 读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
 *
 * @Author ByDWL
 */
@Schema(description = """
        Git 仓库配置分页查询处理器
        
        CQRS 读操作处理器，直接查数据库组装 VO, 不经过领域模型
        读侧可以独立优化 (缓存、宽表、ES), 不影响写侧
        """)
@Slf4j
@Component
@RequiredArgsConstructor
public class GitRepositoryPageQueryHandler {

    private final GitRepositoryMapper gitRepositoryMapper;

    /**
     * 处理 Git 仓库配置分页查询
     *
     * @param query Git 仓库配置分页查询
     * @return 分页结果
     */
    public PageResult<GitRepositoryVO> handle(GitRepositoryPageQuery query) {
        LambdaQueryWrapper<GitRepository> wrapper = new LambdaQueryWrapper<GitRepository>()
                .like(StringUtils.isNotNull(query.getRepoName()),
                        GitRepository::getRepoName, query.getRepoName())
                .eq(Objects.nonNull(query.getStatus()), GitRepository::getStatus, query.getStatus())
                .orderByDesc(GitRepository::getCreatedAt);

        return PageQueryExecutor.execute(gitRepositoryMapper, query, wrapper, GitRepositoryVO::from);
    }
}
