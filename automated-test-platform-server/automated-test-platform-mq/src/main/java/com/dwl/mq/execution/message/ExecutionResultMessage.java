package com.dwl.mq.execution.message;

import com.dwl.model.domain.execution.port.debug.DebugStepResultData;
import com.dwl.model.domain.execution.port.result.ExecutionResultData;
import com.dwl.model.domain.execution.port.result.ExecutionStepData;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 执行结果消息
 * <p>
 * 跨语言契约：字段命名需与执行节点（Playwright）约定一致；
 * status 取 passed、failed、skipped、error 之一
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        执行结果消息
        
        跨语言契约：字段命名需与执行节点（Playwright）约定一致；
        status 取 passed、failed、skipped、error 之一
        """)
public class ExecutionResultMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "执行记录 ID",
            type = "string")
    private Long executionId;

    /**
     * 执行状态
     */
    @Schema(description = "执行状态")
    private String status;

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
     * 执行耗时（毫秒）
     */
    @Schema(description = "执行耗时（毫秒）")
    private Long durationMs;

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
     * 执行录像 URL
     */
    @Schema(description = "执行录像 URL")
    private String videoUrl;

    /**
     * 步骤结果列表
     */
    @Schema(description = "步骤结果列表")
    private List<ExecutionResultStepMessage> steps;

    // 以下字段仅用于单步调试，普通执行保持为空
    /**
     * 调试会话 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "调试会话 ID",
            type = "string")
    private Long debugSessionId;

    /**
     * 调试事件
     */
    @Schema(description = "调试事件",
            example = "STEP")
    private String debugEvent;

    /**
     * 当前步骤序号
     */
    @Schema(description = "当前步骤序号")
    private Integer stepOrder;

    /**
     * 当前步骤截图（Base64）
     */
    @Schema(description = "当前步骤截图（Base64）")
    private String screenshot;

    /**
     * 转换为调试结果数据
     *
     * @return 调试结果数据
     */
    public DebugStepResultData toDebugResultData() {
        return new DebugStepResultData(debugSessionId, executionId, debugEvent, stepOrder,
                screenshot, errorMessage);
    }

    /**
     * 转换为执行域结果数据
     *
     * @return 执行结果数据
     */
    public ExecutionResultData toResultData() {
        List<ExecutionStepData> stepData = Objects.isNull(steps)
                ? List.of()
                : steps.stream().filter(Objects::nonNull).map(ExecutionResultStepMessage::toData).toList();
        return new ExecutionResultData(executionId, status, startTime, endTime, durationMs,
                failedStep, errorMessage, screenshotUrl, videoUrl, stepData);
    }
}
