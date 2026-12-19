package com.dwl.ai.client.dto.risk;

import com.dwl.common.enums.ai.client.AiLlmStatus;
import com.dwl.common.enums.ai.client.AiResultSource;
import com.dwl.common.enums.ai.client.AiRiskLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 风险评估结果
 * <p>
 * 对齐 AI 服务 app/models/risk/result.py，其中 source 与 llmStatus 来自 SourcedResult 基类
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        风险评估结果
        
        对齐 AI 服务 app/models/risk/result.py，其中 source 与 llmStatus 来自 SourcedResult 基类
        """)
public class RiskAssessmentResult {

    /**
     * 结果来源
     */
    @Schema(description = "结果来源")
    private AiResultSource source;

    /**
     * LLM 调用状态
     */
    @Schema(description = "LLM 调用状态")
    private AiLlmStatus llmStatus;

    /**
     * 风险等级
     */
    @Schema(description = "风险等级")
    private AiRiskLevel riskLevel;

    /**
     * 风险因素列表
     */
    @Schema(description = "风险因素列表")
    private List<RiskFactor> riskFactors;

    /**
     * 测试建议
     */
    @Schema(description = "测试建议")
    private String recommendation;

    /**
     * 可能受影响的功能区域
     */
    @Schema(description = "可能受影响的功能区域")
    private List<String> affectedAreas;
}
