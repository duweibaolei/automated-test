package com.dwl.service.code_analysis.application.query;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 风险评估分页查询
 * <p>
 * 风险评估只针对已完成的分析，风险等级过滤基于人工调整优先后的生效等级
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = """
        风险评估分页查询
        
        风险评估只针对已完成的分析，风险等级过滤基于人工调整优先后的生效等级
        """)
public class RiskAssessmentPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID",
            example = "1")
    private Long repoId;

    /**
     * 分支名
     */
    @Schema(description = "分支名",
            example = "main")
    private String branch;

    /**
     * 生效风险等级：high/medium/low
     */
    @Schema(description = "生效风险等级：high/medium/low",
            example = "high")
    private String riskLevel;
}
