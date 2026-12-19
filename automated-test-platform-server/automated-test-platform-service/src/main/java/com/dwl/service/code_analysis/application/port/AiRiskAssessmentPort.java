package com.dwl.service.code_analysis.application.port;

import com.dwl.service.code_analysis.application.port.dto.AiRiskAssessmentRequest;
import com.dwl.service.code_analysis.application.port.dto.AiRiskAssessmentResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Optional;

/**
 * AI 风险评估端口
 * <p>
 * 应用层定义的出站端口，屏蔽 AI 服务的 HTTP 细节
 * 返回空表示 AI 不可用、被禁用或返回异常，调用方按既有策略降级为启发式结果
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 风险评估端口
        
        应用层定义的出站端口，屏蔽 AI 服务的 HTTP 细节
        返回空表示 AI 不可用、被禁用或返回异常，调用方按既有策略降级为启发式结果
        """)
public interface AiRiskAssessmentPort {

    /**
     * 执行 AI 风险评估
     *
     * @param request 风险评估请求
     * @return 风险评估结果，AI 不可用或无可用结果时为空
     */
    Optional<AiRiskAssessmentResult> assess(AiRiskAssessmentRequest request);
}
