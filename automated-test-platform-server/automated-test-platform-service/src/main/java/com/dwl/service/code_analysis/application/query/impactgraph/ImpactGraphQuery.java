package com.dwl.service.code_analysis.application.query.impactgraph;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

import static com.dwl.common.constant.code_analysis.CodeAnalysisConstant.ANALYSIS_ID_REQUIRED_MESSAGE;

/**
 * 影响关系图查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "影响关系图查询")
public class ImpactGraphQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @NotNull(message = ANALYSIS_ID_REQUIRED_MESSAGE)
    @Schema(description = "分析 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long analysisId;
}
