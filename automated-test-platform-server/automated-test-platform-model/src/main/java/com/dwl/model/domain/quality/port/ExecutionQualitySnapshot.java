package com.dwl.model.domain.quality.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 执行记录质量快照
 *
 * @param executionId 执行记录 ID
 * @param caseId      用例 ID
 * @param status      执行状态
 * @param durationMs  执行耗时
 * @Author ByDWL
 */
@Schema(description = "执行记录质量快照")
public record ExecutionQualitySnapshot(
        @Schema(description = "执行记录 ID") Long executionId,
        @Schema(description = "用例 ID") Long caseId,
        @Schema(description = "执行状态") String status,
        @Schema(description = "执行耗时") Long durationMs
) {
}
