package com.dwl.service.quality.application.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报告失败用例视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "报告失败用例视图对象")
public class FailedCaseVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID")
    private Long executionId;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID")
    private Long caseId;

    /**
     * 用例编号
     */
    @Schema(description = "用例编号")
    private String caseNo;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String caseName;

    /**
     * 执行状态：failed/error
     */
    @Schema(description = "执行状态：failed/error")
    private String status;

    /**
     * 失败步骤序号
     */
    @Schema(description = "失败步骤序号")
    private Integer failedStep;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    private String errorMessage;

    /**
     * 失败截图 URL
     */
    @Schema(description = "失败截图 URL")
    private String screenshotUrl;

    /**
     * 执行耗时 (毫秒)
     */
    @Schema(description = "执行耗时 (毫秒)")
    private Long durationMs;

    /**
     * 开始时间
     */
    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    /**
     * 手动标记的失败原因：bug/flaky/env
     */
    @Schema(description = "手动标记的失败原因：bug/flaky/env")
    private String manualReason;

    /**
     * 手动标记的补充说明
     */
    @Schema(description = "手动标记的补充说明")
    private String manualRemark;

    /**
     * AI 分析可能原因
     */
    @Schema(description = "AI 分析可能原因")
    private String aiRootCause;

    /**
     * AI 置信度 (0-100)
     */
    @Schema(description = "AI 置信度 (0-100)")
    private Integer aiConfidence;
}
