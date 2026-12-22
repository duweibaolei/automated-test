package com.dwl.service.code_analysis.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.code_analysis.application.handler.changeanalysis.*;
import com.dwl.service.code_analysis.application.handler.changeanalysis.impactgraph.ImpactGraphQueryHandler;
import com.dwl.service.code_analysis.application.query.*;
import com.dwl.service.code_analysis.application.query.impactgraph.ImpactGraphQuery;
import com.dwl.service.code_analysis.application.vo.*;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.QUERY_REPO_BRANCHES_LOG;

/**
 * 变更分析查询应用服务
 * <p>
 * 代码分析域变更分析的读操作入口，负责编排分页、详情、差异、风险、受影响用例、统计与分支查询处理器，
 * 不包含业务规则；写操作由 {@link ChangeAnalysisCommandService} 承担，CQRS 隔离
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        变更分析查询应用服务
        
        代码分析域变更分析的读操作入口，负责编排分页、详情、差异、风险、受影响用例、统计与分支查询处理器，
        不包含业务规则；写操作由 ChangeAnalysisCommandService 承担，CQRS 隔离
        """)
public class ChangeAnalysisQueryService implements ApplicationService {

    private final ChangeAnalysisPageQueryHandler changeAnalysisPageQueryHandler;
    private final ChangeAnalysisDetailQueryHandler changeAnalysisDetailQueryHandler;
    private final ChangeAnalysisDiffQueryHandler changeAnalysisDiffQueryHandler;
    private final RiskAssessmentPageQueryHandler riskAssessmentPageQueryHandler;
    private final AffectedCasePageQueryHandler affectedCasePageQueryHandler;
    private final ChangeAnalysisStatisticsQueryHandler changeAnalysisStatisticsQueryHandler;
    private final RepositoryBranchQueryHandler repositoryBranchQueryHandler;
    private final ImpactGraphQueryHandler impactGraphQueryHandler;

    /**
     * 分页查询变更分析
     *
     * @param query 变更分析分页查询
     * @return 分页结果
     */
    public PageResult<ChangeAnalysisVO> page(ChangeAnalysisPageQuery query) {
        log.info("分页查询变更分析：repoId={}，status={}，pageNum={}，pageSize={}",
                query.getRepoId(), query.getStatus(), query.getPageNum(), query.getPageSize());
        return changeAnalysisPageQueryHandler.handle(query);
    }

    /**
     * 查询变更分析详情
     *
     * @param query 变更分析详情查询
     * @return 变更分析详情
     */
    public ChangeAnalysisDetailVO getDetail(ChangeAnalysisDetailQuery query) {
        log.info("查询变更分析详情：analysisId={}", query.getAnalysisId());
        return changeAnalysisDetailQueryHandler.handle(query);
    }

    /**
     * 查询变更分析差异
     *
     * @param analysisId 分析 ID
     * @return 脱敏补丁与截断标记
     */
    public ChangeAnalysisDiffVO getDiff(Long analysisId) {
        log.info("查询变更分析差异：analysisId={}", analysisId);
        return changeAnalysisDiffQueryHandler.handle(analysisId);
    }

    /**
     * 查询影响关系图
     *
     * @param query 影响关系图查询
     * @return 影响关系图
     */
    public ImpactGraphVO getImpactGraph(ImpactGraphQuery query) {
        log.info("查询影响关系图：analysisId={}", query.getAnalysisId());
        return impactGraphQueryHandler.handle(query);
    }

    /**
     * 分页查询风险评估
     *
     * @param query 风险评估分页查询
     * @return 分页结果
     */
    public PageResult<RiskAssessmentVO> pageRiskAssessment(RiskAssessmentPageQuery query) {
        log.info("分页查询风险评估：repoId={}，riskLevel={}，pageNum={}，pageSize={}",
                query.getRepoId(), query.getRiskLevel(), query.getPageNum(), query.getPageSize());
        return riskAssessmentPageQueryHandler.handle(query);
    }

    /**
     * 分页查询受影响用例
     *
     * @param query 受影响用例分页查询
     * @return 分页结果
     */
    public PageResult<AffectedCaseVO> pageAffectedCases(AffectedCasePageQuery query) {
        log.info("分页查询受影响用例：analysisId={}，affectedType={}，handlingStatus={}",
                query.getAnalysisId(), query.getAffectedType(), query.getHandlingStatus());
        return affectedCasePageQueryHandler.handle(query);
    }

    /**
     * 查询变更分析统计概览
     *
     * @param query 统计概览查询
     * @return 统计概览
     */
    public ChangeAnalysisStatisticsVO statistics(ChangeAnalysisStatisticsQuery query) {
        log.info("查询变更分析统计：repoId={}，branch={}，triggerSource={}",
                query.getRepoId(), query.getBranch(), query.getTriggerSource());
        return changeAnalysisStatisticsQueryHandler.handle(query);
    }

    /**
     * 查询仓库分支列表
     *
     * @param repoId 仓库 ID
     * @return 分支名列表
     */
    public List<String> listBranches(Long repoId) {
        log.info(QUERY_REPO_BRANCHES_LOG, repoId);
        return repositoryBranchQueryHandler.handle(repoId);
    }
}
