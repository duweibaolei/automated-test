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
 * 变更分析分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "变更分析分页查询")
public class ChangeAnalysisPageQuery extends PageQuery {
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
     * 风险等级：high/medium/low
     */
    @Schema(description = "风险等级：high/medium/low",
            example = "high")
    private String riskLevel;

    /**
     * 状态：running/completed/failed
     */
    @Schema(description = "状态：running/completed/failed",
            example = "completed")
    private String status;

    /**
     * 触发来源：auto/manual
     */
    @Schema(description = "触发来源：auto/manual",
            example = "auto")
    private String triggerSource;
}
