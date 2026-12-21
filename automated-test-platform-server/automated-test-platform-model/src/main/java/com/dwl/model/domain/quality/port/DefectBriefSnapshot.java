package com.dwl.model.domain.quality.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 缺陷简要快照
 *
 * @param executionId 关联执行记录 ID
 * @param caseId      关联用例 ID
 * @Author ByDWL
 */
@Schema(description = "缺陷简要快照")
public record DefectBriefSnapshot(
        @Schema(description = "关联执行记录 ID") Long executionId,
        @Schema(description = "关联用例 ID") Long caseId
) {
}
