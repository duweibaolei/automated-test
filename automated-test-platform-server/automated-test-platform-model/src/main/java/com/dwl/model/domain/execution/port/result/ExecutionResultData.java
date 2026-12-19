package com.dwl.model.domain.execution.port.result;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 执行结果数据
 * <p>
 * 执行节点回传的单条执行记录结果，状态取值与 task_execution.status 一致：
 *
 * @param executionId   执行记录 ID
 * @param status        执行状态
 * @param startTime     开始时间
 * @param endTime       结束时间
 * @param durationMs    执行耗时 (毫秒)
 * @param failedStep    失败步骤序号
 * @param errorMessage  错误信息
 * @param screenshotUrl 失败截图 URL
 * @param videoUrl      执行录像 URL
 * @param steps         步骤结果列表
 * @Author ByDWL
 */
@Schema(description = """
        执行结果数据
        
        执行节点回传的单条执行记录结果，状态取值与 task_execution.status 一致：
        """)
public record ExecutionResultData(
        @Schema(description = "执行记录 ID") Long executionId,
        @Schema(description = "执行状态") String status,
        @Schema(description = "开始时间") LocalDateTime startTime,
        @Schema(description = "结束时间") LocalDateTime endTime,
        @Schema(description = "执行耗时（毫秒）") Long durationMs,
        @Schema(description = "失败步骤序号") Integer failedStep,
        @Schema(description = "错误信息") String errorMessage,
        @Schema(description = "失败截图 URL") String screenshotUrl,
        @Schema(description = "执行录像 URL") String videoUrl,
        @Schema(description = "步骤结果列表") List<ExecutionStepData> steps
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
