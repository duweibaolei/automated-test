package com.dwl.service.code_analysis.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 风险评估结果
 * <p>
 * AI 服务返回的风险等级、来源与风险因素，由应用层映射到变更分析聚合根
 * 来源仅使用约定值 {@code llm} 与 {@code heuristic}，便于区分真实模型结果与规则兜底
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        AI 风险评估结果
        
        AI 服务返回的风险等级、来源与风险因素，由应用层映射到变更分析聚合根
        来源仅使用约定值 llm 与 heuristic，便于区分真实模型结果与规则兜底
        """)
public class AiRiskAssessmentResult implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 风险等级：high/medium/low
     */
    @Schema(description = "风险等级：high/medium/low",
            example = "medium")
    private String riskLevel;

    /**
     * 结果来源：llm/heuristic
     */
    @Schema(description = "结果来源：llm/heuristic",
            example = "llm")
    private String source;

    /**
     * 风险因素列表
     */
    @Schema(description = "风险因素列表")
    @Builder.Default
    private List<RiskFactorItem> riskFactors = new ArrayList<>();

    /**
     * 风险因素
     * <p>
     * AI 服务以「因素名 + 取值」描述风险构成
     */
    @Data
    @Builder
    @Schema(description = "风险因素")
    public static class RiskFactorItem implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 因素名称
         */
        @Schema(description = "因素名称")
        private String name;

        /**
         * 因素取值
         */
        @Schema(description = "因素取值")
        private String value;
    }
}
