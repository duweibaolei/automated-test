package com.dwl.model.domain.quality.port;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报告失败用例快照
 * <p>
 * 质量报表域需要的失败用例展示字段，由 ACL 跨域读取执行记录与用例后组装
 *
 * @param executionId   执行记录 ID
 * @param caseId        用例 ID
 * @param caseNo        用例编号
 * @param caseName      用例名称
 * @param status        执行状态
 * @param retryIndex    重试序号，空值按首次执行处理
 * @param failedStep    失败步骤序号
 * @param errorMessage  错误信息
 * @param screenshotUrl 失败截图 URL
 * @param durationMs    执行耗时 (毫秒)
 * @param startTime     开始时间
 * @param endTime       结束时间
 * @Author ByDWL
 */
@Schema(description = """
        报告失败用例快照
        
        质量报表域需要的失败用例展示字段，由 ACL 跨域读取执行记录与用例后组装
        """)
public record FailedCaseSnapshot(
        @Schema(description = "执行记录 ID") Long executionId,
        @Schema(description = "用例 ID") Long caseId,
        @Schema(description = "用例编号") String caseNo,
        @Schema(description = "用例名称") String caseName,
        @Schema(description = "执行状态") String status,
        @Schema(description = "重试序号，空值按首次执行处理") Integer retryIndex,
        @Schema(description = "失败步骤序号") Integer failedStep,
        @Schema(description = "错误信息") String errorMessage,
        @Schema(description = "失败截图 URL") String screenshotUrl,
        @Schema(description = "执行耗时（毫秒）") Long durationMs,
        @Schema(description = "开始时间") LocalDateTime startTime,
        @Schema(description = "结束时间") LocalDateTime endTime
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
