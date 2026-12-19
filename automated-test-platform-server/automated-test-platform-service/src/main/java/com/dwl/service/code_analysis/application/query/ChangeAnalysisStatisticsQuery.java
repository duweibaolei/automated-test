package com.dwl.service.code_analysis.application.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 变更分析统计概览查询
 * <p>
 * 统计口径与列表筛选保持一致，三个条件均为可选
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        变更分析统计概览查询
        
        统计口径与列表筛选保持一致，三个条件均为可选
        """)
public class ChangeAnalysisStatisticsQuery implements Serializable {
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
     * 触发来源：auto/manual
     */
    @Schema(description = "触发来源：auto/manual",
            example = "auto")
    private String triggerSource;
}
