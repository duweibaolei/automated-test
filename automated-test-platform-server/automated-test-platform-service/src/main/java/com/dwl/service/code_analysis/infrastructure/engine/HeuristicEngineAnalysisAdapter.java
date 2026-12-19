package com.dwl.service.code_analysis.infrastructure.engine;

import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.model.domain.code_analysis.policy.RiskAssessmentPolicy;
import com.dwl.service.code_analysis.application.port.EngineAnalysisPort;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisRequest;
import com.dwl.service.code_analysis.application.port.dto.EngineAnalysisResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 启发式引擎分析实现
 * <p>
 * EngineAnalysisPort 的本地回落实现，不依赖 C 引擎与 gRPC
 * 风险等级/摘要/测试建议统一由 {@link RiskAssessmentPolicy} 推导，
 * 影响范围由 {@link ScopeKeywordResolver} 按提交信息关键字推导，
 * 与引擎分析路径共用同一份规则
 * C 引擎不可用时由装配层回落到本实现，应用层无需改动
 *
 * @Author ByDWL
 */
@Slf4j
@Schema(description = """
        启发式引擎分析实现
        
        EngineAnalysisPort 的本地回落实现，不依赖 C 引擎与 gRPC风险等级/摘要/测试建议统一由 RiskAssessmentPolicy 推导，影响范围由 ScopeKeywordResolver 按提交信息关键字推导，与引擎分析路径共用同一份规则C 引擎不可用时由装配层回落到本实现，应用层无需改动
        """)
public class HeuristicEngineAnalysisAdapter implements EngineAnalysisPort {

    /**
     * 执行启发式分析
     *
     * @param request 分析请求
     * @return 分析结果
     */
    @Override
    public EngineAnalysisResult analyze(EngineAnalysisRequest request) {
        RiskLevel riskLevel = RiskAssessmentPolicy.assess(request.getChangedFiles(),
                request.getAdditions(), request.getDeletions());
        List<EngineAnalysisResult.AffectedScopeDraft> scopes =
                ScopeKeywordResolver.resolve(request.getCommitMessages());

        EngineAnalysisResult result = EngineAnalysisResult.builder()
                .riskLevel(riskLevel.getCode())
                .summary(RiskAssessmentPolicy.summary(request.getChangedFiles(),
                        request.getAdditions(), request.getDeletions()))
                .testSuggestion(RiskAssessmentPolicy.suggestion(riskLevel))
                .affectedScopes(scopes)
                .build();

        log.info("启发式分析完成：repoId={}，branch={}，riskLevel={}，scopes={}",
                request.getRepoId(), request.getBranch(), riskLevel.getCode(), scopes.size());
        return result;
    }
}
