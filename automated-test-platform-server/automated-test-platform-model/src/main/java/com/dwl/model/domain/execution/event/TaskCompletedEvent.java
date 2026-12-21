package com.dwl.model.domain.execution.event;

import com.dwl.common.ddd.DomainEvent;
import com.dwl.model.domain.execution.aggregate.TestTask;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 测试任务完成事件
 * <p>
 * 任务的全部执行记录进入终态后发布，下游用于自动生成测试报告与质量统计
 *
 * @Author ByDWL
 */
@Getter
@ToString(callSuper = true)
@Schema(description = """
        测试任务完成事件
        
        任务的全部执行记录进入终态后发布，下游用于自动生成测试报告与质量统计
        """)
public class TaskCompletedEvent extends DomainEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID")
    private final Long taskId;

    /**
     * 任务编号
     */
    @Schema(description = "任务编号")
    private final String taskNo;

    /**
     * 任务名称
     */
    @Schema(description = "任务名称")
    private final String taskName;

    /**
     * 任务终态：completed
     */
    @Schema(description = "任务终态")
    private final String status;

    /**
     * 总用例数
     */
    @Schema(description = "总用例数")
    private final Integer totalCount;

    /**
     * 通过数
     */
    @Schema(description = "通过数")
    private final Integer passCount;

    /**
     * 失败数
     */
    @Schema(description = "失败数")
    private final Integer failCount;

    /**
     * 跳过数
     */
    @Schema(description = "跳过数")
    private final Integer skipCount;

    /**
     * 开始时间
     */
    @Schema(description = "开始时间")
    private final LocalDateTime startTime;

    /**
     * 结束时间
     */
    @Schema(description = "结束时间")
    private final LocalDateTime endTime;

    /**
     * 执行耗时 (毫秒)
     */
    @Schema(description = "执行耗时（毫秒）")
    private final Long durationMs;

    /**
     * 执行次数，同一任务重跑时递增
     */
    @Schema(description = "执行次数")
    private final Integer attemptNo;

    /**
     * 完成时间
     */
    @Schema(description = "完成时间")
    private final LocalDateTime completedAt;

    /**
     * 构造函数
     *
     * @param testTask 已完成的任务聚合根
     */
    public TaskCompletedEvent(TestTask testTask) {
        super();
        this.taskId = testTask.getId();
        this.taskNo = testTask.getTaskNo();
        this.taskName = testTask.getTaskName();
        this.status = testTask.getStatus();
        this.totalCount = testTask.getTotalCount();
        this.passCount = testTask.getPassCount();
        this.failCount = testTask.getFailCount();
        this.skipCount = testTask.getSkipCount();
        this.startTime = testTask.getStartTime();
        this.endTime = testTask.getEndTime();
        this.durationMs = testTask.getDurationMs();
        this.attemptNo = Objects.isNull(testTask.getAttemptNo()) ? 1 : testTask.getAttemptNo();
        this.completedAt = LocalDateTime.now();
    }

    /**
     * 使用载荷构造事件
     *
     * @param payload 任务完成事件载荷
     */
    private TaskCompletedEvent(Payload payload) {
        super(payload.eventId(), payload.occurredAt(), payload.eventType());
        this.taskId = payload.taskId();
        this.taskNo = payload.taskNo();
        this.taskName = payload.taskName();
        this.status = payload.status();
        this.totalCount = payload.totalCount();
        this.passCount = payload.passCount();
        this.failCount = payload.failCount();
        this.skipCount = payload.skipCount();
        this.startTime = payload.startTime();
        this.endTime = payload.endTime();
        this.durationMs = payload.durationMs();
        // 历史消息不含执行次数，按首次执行处理
        this.attemptNo = Objects.isNull(payload.attemptNo()) ? 1 : payload.attemptNo();
        this.completedAt = payload.completedAt();
    }

    /**
     * 反序列化构造入口：由 MQ 消费端按事件载荷还原事件实例
     *
     * @param payload 任务完成事件载荷
     * @return 任务完成事件
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static TaskCompletedEvent fromPayload(Payload payload) {
        return new TaskCompletedEvent(payload);
    }

    /**
     * 聚合根标识
     *
     * @return 任务 ID 字符串
     */
    @Override
    public String aggregateId() {
        return Objects.isNull(taskId) ? null : String.valueOf(taskId);
    }

    /**
     * 任务完成事件载荷
     * <p>
     * 与 MQ 消息的扁平 JSON 字段一一对应，供消费端反序列化使用
     *
     * @param eventId     事件唯一标识
     * @param occurredAt  事件发生时间
     * @param eventType   事件类型
     * @param taskId      任务 ID
     * @param taskNo      任务编号
     * @param taskName    任务名称
     * @param status      任务终态
     * @param totalCount  总用例数
     * @param passCount   通过数
     * @param failCount   失败数
     * @param skipCount   跳过数
     * @param startTime   开始时间
     * @param endTime     结束时间
     * @param durationMs  执行耗时（毫秒）
     * @param attemptNo   执行次数，同一任务重跑时递增
     * @param completedAt 完成时间
     * @Author ByDWL
     */
    @Builder
    @Schema(description = """
            任务完成事件载荷
            
            与 MQ 消息的扁平 JSON 字段一一对应，供消费端反序列化使用
            """)
    public record Payload(
            @JsonProperty("eventId") @Schema(description = "事件唯一标识") String eventId,
            @JsonProperty("occurredAt") @Schema(description = "事件发生时间") LocalDateTime occurredAt,
            @JsonProperty("eventType") @Schema(description = "事件类型") String eventType,
            @JsonProperty("taskId") @Schema(description = "任务 ID") Long taskId,
            @JsonProperty("taskNo") @Schema(description = "任务编号") String taskNo,
            @JsonProperty("taskName") @Schema(description = "任务名称") String taskName,
            @JsonProperty("status") @Schema(description = "任务终态") String status,
            @JsonProperty("totalCount") @Schema(description = "总用例数") Integer totalCount,
            @JsonProperty("passCount") @Schema(description = "通过数") Integer passCount,
            @JsonProperty("failCount") @Schema(description = "失败数") Integer failCount,
            @JsonProperty("skipCount") @Schema(description = "跳过数") Integer skipCount,
            @JsonProperty("startTime") @Schema(description = "开始时间") LocalDateTime startTime,
            @JsonProperty("endTime") @Schema(description = "结束时间") LocalDateTime endTime,
            @JsonProperty("durationMs") @Schema(description = "执行耗时（毫秒）") Long durationMs,
            @JsonProperty("attemptNo") @Schema(description = "执行次数") Integer attemptNo,
            @JsonProperty("completedAt") @Schema(description = "完成时间") LocalDateTime completedAt
    ) implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
    }

}