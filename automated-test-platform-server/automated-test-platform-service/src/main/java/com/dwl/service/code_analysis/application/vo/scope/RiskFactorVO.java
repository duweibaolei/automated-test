package com.dwl.service.code_analysis.application.vo.scope;

import com.dwl.common.enums.code_analysis.risk.RiskFactor;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 风险因素视图对象
 * <p>
 * 查询侧根据分析记录已有字段派生的风险构成项，用于前端展示风险评分来源
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        风险因素视图对象
        
        查询侧根据分析记录已有字段派生的风险构成项，用于前端展示风险评分来源
        """)
public class RiskFactorVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 风险因素编码
     */
    @Schema(description = "风险因素编码",
            example = "RISK_LEVEL",
            implementation = RiskFactor.class)
    private String code;

    /**
     * 风险因素名称
     */
    @Schema(description = "风险因素名称",
            example = "AI 风险等级")
    private String name;

    /**
     * 该因素贡献的分数
     */
    @Schema(description = "该因素贡献的分数",
            example = "50")
    private Integer score;

    /**
     * 风险因素说明
     */
    @Schema(description = "风险因素说明",
            example = "AI 风险等级：high")
    private String description;
}
