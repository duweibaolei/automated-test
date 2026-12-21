package com.dwl.model.domain.code_analysis.valueobject;

import com.dwl.common.enums.code_analysis.RiskLevel;
import com.dwl.common.enums.code_analysis.risk.RiskFactor;
import com.dwl.common.util.StringUtils;
import com.dwl.common.util.json.JsonUtils;
import com.dwl.model.domain.code_analysis.aggregate.ChangeAnalysis;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import static com.dwl.common.constant.CommonConstant.EMPTY_JSON_ARRAY;
import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.*;

/**
 * 风险评估值对象
 * <p>
 * 风险分数与风险因素在写入侧计算一次并随分析落库，查询侧只读取库内结果，
 * 保证同一份分析在任何入口看到的分数一致；
 * 写入侧公式：分数 = 风险等级基础分 + 变更规模分 + 代码改动量分 + 影响范围分 + 受影响用例分，上限 100
 *
 * @param score   风险分数（0-100）
 * @param factors 风险因素列表
 * @Author ByDWL
 */
@Schema(description = """
        风险评估值对象
        
        风险分数与风险因素在写入侧计算一次并随分析落库，查询侧只读取库内结果，保证同一份分析在任何入口看到的分数一致
        """)
public record RiskAssessment(
        @Schema(description = "风险分数（0-100）") int score,
        @Schema(description = "风险因素列表") List<Factor> factors
) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 紧凑构造：风险因素列表不可变且不为 null
     */
    public RiskAssessment {
        factors = Objects.isNull(factors) ? Collections.emptyList() : List.copyOf(factors);
    }

    /**
     * 计算风险评估结果，供写入侧落库
     *
     * @param analysis           变更分析聚合根，变更规模取自聚合字段
     * @param affectedScopeCount 影响范围数量
     * @param affectedCaseCount  受影响用例数量
     * @return 风险评估结果
     */
    public static RiskAssessment assess(ChangeAnalysis analysis, int affectedScopeCount,
                                        int affectedCaseCount) {
        return assess(analysis, affectedScopeCount, affectedCaseCount, Collections.emptyList(), null);
    }

    /**
     * 计算风险评估结果，供写入侧落库，并合并 AI 风险因素与来源标记
     *
     * @param analysis           变更分析聚合根，变更规模取自聚合字段
     * @param affectedScopeCount 影响范围数量
     * @param affectedCaseCount  受影响用例数量
     * @param aiFactors          AI 返回的风险因素，为空时只保留本地计算因素
     * @param riskSource         风险等级来源：llm
     * @return 风险评估结果
     */
    public static RiskAssessment assess(ChangeAnalysis analysis, int affectedScopeCount,
                                        int affectedCaseCount, List<Factor> aiFactors,
                                        String riskSource) {
        String effectiveRiskLevel = effectiveRiskLevel(analysis);
        int levelScore = baseScore(effectiveRiskLevel);

        ChangeScale scale = ChangeScale.of(analysis.getChangedFiles(), analysis.getAdditions(),
                analysis.getDeletions());
        // 变更规模未知时不计规模分与改动量分，避免把「未知」当「零风险」
        boolean scaleKnown = scale.isKnown();
        int scaleScore = scaleKnown
                ? Math.min(RISK_MAX_SCALE_SCORE, scale.changedFiles() * RISK_SCORE_PER_CHANGED_FILE) : 0;
        int churnScore = scaleKnown
                ? Math.min(RISK_MAX_CHURN_SCORE, scale.changedLines() / RISK_CHURN_PER_SCORE) : 0;
        int scopeScore = Math.min(RISK_MAX_SCOPE_SCORE, Math.max(0, affectedScopeCount) * RISK_SCORE_PER_SCOPE);
        int caseScore = Math.clamp(affectedCaseCount, 0, RISK_MAX_CASE_SCORE);

        int riskScore = Math.min(RISK_MAX_SCORE, levelScore + scaleScore + churnScore + scopeScore + caseScore);
        List<Factor> riskFactors = new ArrayList<>();
        appendBaseFactors(riskFactors, analysis, effectiveRiskLevel, levelScore, scale, scaleScore, churnScore);
        appendImpactFactors(riskFactors, affectedScopeCount, scopeScore, affectedCaseCount, caseScore);
        if (StringUtils.isNotNull(riskSource)) {
            riskFactors.add(factor(RiskFactor.RISK_SOURCE.getCode(), RiskFactor.RISK_SOURCE.getName(), 0,
                    RISK_FACTOR_DESC_RISK_SOURCE_PREFIX + riskSource));
        }
        if (Objects.nonNull(aiFactors)) {
            riskFactors.addAll(aiFactors);
        }
        return new RiskAssessment(riskScore, riskFactors);
    }

    /**
     * 计算生效风险等级，人工调整优先
     *
     * @param analysis 变更分析聚合根
     * @return 生效风险等级
     */
    private static String effectiveRiskLevel(ChangeAnalysis analysis) {
        return StringUtils.isNotNull(analysis.getRiskLevelManual())
                ? analysis.getRiskLevelManual() : analysis.getRiskLevel();
    }

    /**
     * 获取风险等级基础分
     *
     * @param riskLevel 风险等级
     * @return 基础分
     */
    private static int baseScore(String riskLevel) {
        if (RiskLevel.HIGH.getCode().equals(riskLevel)) {
            return RISK_HIGH_BASE_SCORE;
        }
        if (RiskLevel.MEDIUM.getCode().equals(riskLevel)) {
            return RISK_MEDIUM_BASE_SCORE;
        }
        return RISK_LOW_BASE_SCORE;
    }

    /**
     * 追加风险等级与变更规模相关因素
     *
     * @param factors            风险因素列表
     * @param analysis           变更分析聚合根
     * @param effectiveRiskLevel 生效风险等级
     * @param levelScore         风险等级基础分
     * @param scale              变更规模
     * @param scaleScore         变更规模分
     * @param churnScore         代码改动量分
     */
    private static void appendBaseFactors(List<Factor> factors, ChangeAnalysis analysis,
                                          String effectiveRiskLevel, int levelScore,
                                          ChangeScale scale, int scaleScore, int churnScore) {
        factors.add(factor(RiskFactor.RISK_LEVEL.getCode(), RiskFactor.RISK_LEVEL.getName(), levelScore,
                RISK_FACTOR_DESC_RISK_LEVEL_PREFIX + effectiveRiskLevel));

        if (StringUtils.isNotNull(analysis.getRiskLevelManual())
                && !Objects.equals(analysis.getRiskLevelManual(), analysis.getRiskLevel())) {
            String detail = RISK_FACTOR_DESC_MANUAL_ADJUSTED_PREFIX + analysis.getRiskLevelManual();
            if (StringUtils.isNotNull(analysis.getRiskAdjustReason())) {
                detail = detail + RISK_FACTOR_DESC_MANUAL_ADJUST_REASON_PREFIX
                        + analysis.getRiskAdjustReason();
            }
            factors.add(factor(RiskFactor.MANUAL_ADJUSTED.getCode(), RiskFactor.MANUAL_ADJUSTED.getName(), 0, detail));
        }
        if (!scale.isKnown()) {
            factors.add(factor(RiskFactor.CHANGE_SCALE_UNKNOWN.getCode(), RiskFactor.CHANGE_SCALE_UNKNOWN.getName(), 0,
                    RISK_FACTOR_DESC_CHANGE_SCALE_UNKNOWN));
            return;
        }
        if (scaleScore > 0) {
            factors.add(factor(RiskFactor.CHANGE_SCALE.getCode(), RiskFactor.CHANGE_SCALE.getName(), scaleScore,
                    scale.changedFiles() + RISK_FACTOR_DESC_CHANGE_SCALE_SUFFIX));
        }
        if (churnScore > 0) {
            factors.add(factor(RiskFactor.CHURN.getCode(), RiskFactor.CHURN.getName(), churnScore,
                    RISK_FACTOR_DESC_CHURN_ADDED_PREFIX + scale.additions()
                            + RISK_FACTOR_DESC_CHURN_DELETED_PREFIX + scale.deletions()
                            + RISK_FACTOR_DESC_CHURN_SUFFIX));
        }
    }

    /**
     * 追加影响范围与受影响用例因素
     *
     * @param factors            风险因素列表
     * @param affectedScopeCount 影响范围数量
     * @param scopeScore         影响范围分
     * @param affectedCaseCount  受影响用例数量
     * @param caseScore          受影响用例分
     */
    private static void appendImpactFactors(List<Factor> factors, int affectedScopeCount,
                                            int scopeScore, int affectedCaseCount, int caseScore) {
        if (scopeScore > 0) {
            factors.add(factor(RiskFactor.AFFECTED_SCOPE.getCode(), RiskFactor.AFFECTED_SCOPE.getName(), scopeScore,
                    affectedScopeCount + RISK_FACTOR_DESC_AFFECTED_SCOPE_SUFFIX));
        }
        if (caseScore > 0) {
            factors.add(factor(RiskFactor.AFFECTED_CASE.getCode(), RiskFactor.AFFECTED_CASE.getName(), caseScore,
                    affectedCaseCount + RISK_FACTOR_DESC_AFFECTED_CASE_SUFFIX));
        }
    }

    /**
     * 构建单个风险因素
     *
     * @param code        编码
     * @param name        名称
     * @param score       分数
     * @param description 说明
     * @return 风险因素
     */
    private static Factor factor(String code, String name, int score, String description) {
        return new Factor(code, name, score, description);
    }

    /**
     * 将风险因素序列化为 JSON
     *
     * @return 风险因素 JSON，序列化失败时返回空列表 JSON
     */
    public String factorsJson() {
        try {
            return JsonUtils.lenientMapper().writeValueAsString(factors);
        } catch (Exception exception) {
            return EMPTY_JSON_ARRAY;
        }
    }

    /**
     * 风险因素值对象
     * <p>
     * 字段名与落库 JSON 及查询侧风险因素 VO 保持一致
     *
     * @param code        因素编码
     * @param name        因素名称
     * @param score       贡献分数
     * @param description 因素说明
     * @Author ByDWL
     */
    @Schema(description = """
            风险因素值对象
            
            字段名与落库 JSON 及查询侧风险因素 VO 保持一致
            """)
    public record Factor(
            @Schema(description = "因素编码") String code,
            @Schema(description = "因素名称") String name,
            @Schema(description = "贡献分数") int score,
            @Schema(description = "因素说明") String description
    ) implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;
    }
}