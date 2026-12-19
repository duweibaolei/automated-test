package com.dwl.service.execution.application.vo.execution;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行过程日志视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "执行过程日志视图对象")
public class ExecutionLogVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID")
    private Long executionId;

    /**
     * 单调递增序号
     */
    @Schema(description = "单调递增序号")
    private Long seq;

    /**
     * 日志时间
     */
    @Schema(description = "日志时间")
    private String time;

    /**
     * 日志级别
     */
    @Schema(description = "日志级别",
            example = "info")
    private String level;

    /**
     * 日志正文
     */
    @Schema(description = "日志正文")
    private String message;

    /**
     * 关联步骤序号
     */
    @Schema(description = "关联步骤序号")
    private Integer stepOrder;

    /**
     * 用例编号
     */
    @Schema(description = "用例编号")
    private String caseNo;
}
