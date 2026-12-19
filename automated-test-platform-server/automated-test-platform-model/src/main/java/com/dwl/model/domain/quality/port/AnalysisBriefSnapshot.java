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
        Long analysisId,
        String analysisNo,
        String branch,
        Integer additions,
        Integer deletions
) {
}
