package com.dwl.model.domain.quality.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 变更分析简要快照
 *
 * @param analysisId 分析 ID
 * @param analysisNo 分析编号
 * @param branch     分支名
 * @param additions  新增行数
 * @param deletions  删除行数
 * @Author ByDWL
 */
@Schema(description = "变更分析简要快照")
public record AnalysisBriefSnapshot(
        @Schema(description = "分析 ID") Long analysisId,
        @Schema(description = "分析编号") String analysisNo,
        @Schema(description = "分支名") String branch,
        @Schema(description = "新增行数") Integer additions,
        @Schema(description = "删除行数") Integer deletions
) {
}
