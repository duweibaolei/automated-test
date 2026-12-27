package com.dwl.service.system.application.service.gitrepository;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.system.application.handler.gitrepository.query.GitRepositoryDetailQueryHandler;
import com.dwl.service.system.application.handler.gitrepository.query.GitRepositoryPageQueryHandler;
import com.dwl.service.system.application.handler.gitrepository.query.RepositoryBranchListQueryHandler;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryDetailQuery;
import com.dwl.service.system.application.query.gitrepository.GitRepositoryPageQuery;
import com.dwl.service.system.application.query.gitrepository.RepositoryBranchListQuery;
import com.dwl.service.system.application.vo.gitrepository.GitRepositoryVO;
import com.dwl.service.system.application.vo.gitrepository.RepositoryBranchListVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.QUERY_REPO_BRANCHES_LOG;

/**
 * Git 仓库配置查询应用服务
 * <p>
 * 负责仓库详情、分页与分支缓存查询的 QueryHandler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        Git 仓库配置查询应用服务
        
        负责仓库详情、分页与分支缓存查询的 QueryHandler 编排，不包含业务规则
        """)
public class GitRepositoryQueryService implements ApplicationService {

    /** 协作依赖：{@link GitRepositoryPageQueryHandler} */
    private final GitRepositoryPageQueryHandler gitRepositoryPageQueryHandler;
    /** 协作依赖：{@link GitRepositoryDetailQueryHandler} */
    private final GitRepositoryDetailQueryHandler gitRepositoryDetailQueryHandler;
    /** 协作依赖：{@link RepositoryBranchListQueryHandler} */
    private final RepositoryBranchListQueryHandler repositoryBranchListQueryHandler;

    /**
     * 查询 Git 仓库配置详情
     *
     * @param query Git 仓库配置详情查询
     * @return Git 仓库配置 VO
     */
    public GitRepositoryVO getDetail(GitRepositoryDetailQuery query) {
        log.info("查询 Git 仓库详情：repoId={}", query.getRepoId());
        return gitRepositoryDetailQueryHandler.handle(query);
    }

    /**
     * 分页查询 Git 仓库配置
     *
     * @param query Git 仓库配置分页查询
     * @return 分页结果
     */
    public PageResult<GitRepositoryVO> page(GitRepositoryPageQuery query) {
        log.info("分页查询 Git 仓库：repoName={}，status={}，pageNum={}，pageSize={}",
                query.getRepoName(), query.getStatus(), query.getPageNum(), query.getPageSize());
        return gitRepositoryPageQueryHandler.handle(query);
    }

    /**
     * 查询仓库分支缓存
     *
     * @param query 仓库分支缓存查询
     * @return 分支缓存视图
     */
    public RepositoryBranchListVO listBranches(RepositoryBranchListQuery query) {
        log.info(QUERY_REPO_BRANCHES_LOG, query.getRepoId());
        return repositoryBranchListQueryHandler.handle(query);
    }
}