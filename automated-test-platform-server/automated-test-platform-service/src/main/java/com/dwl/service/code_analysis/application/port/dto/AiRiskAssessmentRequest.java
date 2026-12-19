package com.dwl.service.code_analysis.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 风险评估请求
 * <p>
 * 应用层传给 AI 风险评估端口的最小上下文，不包含领域实体
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        AI 风险评估请求
        
        应用层传给 AI 风险评估端口的最小上下文，不包含领域实体
        """)
public class AiRiskAssessmentRequest implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变更文件路径列表，AI 服务要求至少一项
     */
    @Schema(description = "变更文件路径列表，AI 服务要求至少一项")
    @Builder.Default
    private List<String> changedFiles = new ArrayList<>();

    /**
     * 变更描述
     */
    @Schema(description = "变更描述")
    private String changeDescription;
}
