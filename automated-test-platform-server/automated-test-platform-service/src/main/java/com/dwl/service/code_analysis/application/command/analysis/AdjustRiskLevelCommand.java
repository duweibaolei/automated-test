package com.dwl.service.code_analysis.application.command.analysis;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 调整风险等级命令
 * <p>
 * 写入人工调整的风险等级与原因，分析 ID 以接口路径为准
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        调整风险等级命令
        
        写入人工调整的风险等级与原因，分析 ID 以接口路径为准
        """)
public class AdjustRiskLevelCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 手动调整风险等级：high/medium/low
     */
    @NotBlank(message = "手动调整风险等级不能为空")
    @Pattern(regexp = "high|medium|low", message = "风险等级只能为 high/medium/low")
    @Schema(description = "手动调整风险等级：high/medium/low",
            example = "high",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String riskLevelManual;

    /**
     * 风险等级调整原因
     */
    @Size(max = 500, message = "风险等级调整原因不能超过 500 字符")
    @Schema(description = "风险等级调整原因",
            example = "涉及核心认证链路，手动上调为高风险")
    private String riskAdjustReason;
}
