package com.dwl.model.domain.quality.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用例简要快照
 *
 * @param caseId   用例 ID
 * @param caseNo   用例编号
 * @param caseName 用例名称
 * @Author ByDWL
 */
@Schema(description = "用例简要快照")
public record CaseBriefSnapshot(
        @Schema(description = "用例 ID") Long caseId,
        @Schema(description = "用例编号") String caseNo,
        @Schema(description = "用例名称") String caseName
) {
}
