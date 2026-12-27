package com.dwl.service.code_analysis.application.service;

import com.dwl.common.ddd.ApplicationService;
import com.dwl.common.result.PageResult;
import com.dwl.service.code_analysis.application.handler.changeanalysis.query.scope.AffectedCasePageQueryHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.query.analysis.ChangeAnalysisDiffQueryHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.query.scope.RiskAssessmentPageQueryHandler;
import com.dwl.service.code_analysis.application.handler.changeanalysis.impactgraph.ImpactGraphQueryHandler;
import com.dwl.service.code_analysis.application.query.AffectedCasePageQuery;
import com.dwl.service.code_analysis.application.query.RiskAssessmentPageQuery;
import com.dwl.service.code_analysis.application.query.impactgraph.ImpactGraphQuery;
import com.dwl.service.code_analysis.application.vo.scope.AffectedCaseVO;
import com.dwl.service.code_analysis.application.vo.analysis.ChangeAnalysisDiffVO;
import com.dwl.service.code_analysis.application.vo.scope.RiskAssessmentVO;
import com.dwl.service.code_analysis.application.vo.impactgraph.ImpactGraphVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 变更分析影响类查询服务
 * <p>
 * 负责差异、影响关系图、风险评估与受影响用例查询的 Handler 编排，不包含业务规则
 *
 * @Author ByDWL
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Schema(description = """
        变更分析影响类查询服务
        
        负责差异、影响关系图、风险评估与受影响用例查询的 Handler 编排，不包含业务规则
        """)
public class ChangeAnalysisImpactQueryService implements ApplicationService {

    /** 协作依赖：{@link ChangeAnalysisDiffQueryHandler} */
    private final ChangeAnalysisDiffQueryHandler changeAnalysisDiffQueryHandler;
    /** 协作依赖：{@link RiskAssessmentPageQueryHandler} */
    private final RiskAssessmentPageQueryHandler riskAssessmentPageQueryHandler;
    /** 协作依赖：{@link AffectedCasePageQueryHandler} */
    private final AffectedCasePageQueryHandler affectedCasePageQueryHandler;
    /** 协作依赖：{@link ImpactGraphQueryHandler} */
    private final ImpactGraphQueryHandler impactGraphQueryHandler;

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
}