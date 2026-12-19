package com.dwl.model.domain.quality.port;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 任务完成快照
 * <p>
 * 由任务完成事件映射而来，报告生成只需要这些展示与统计字段，不依赖执行域事件类型
 *
 * @param taskId     任务 ID
 * @param taskNo     任务编号
 * @param taskName   任务名称
 * @param status     任务终态：completed/failed
 * @param totalCount 总用例数
 * @param passCount  通过数
 * @param failCount  失败数
 * @param skipCount  跳过数
 * @param startTime  开始时间
 * @param endTime    结束时间
 * @param durationMs 执行耗时 (毫秒)
 * @param attemptNo  执行次数
 * @Author ByDWL
 */
@Schema(description = """
        任务完成快照
        
        由任务完成事件映射而来，报告生成只需要这些展示与统计字段，不依赖执行域事件类型
        """)
public record TaskCompletionSnapshot(
        @Schema(description = "任务 ID") Long taskId,
        @Schema(description = "任务编号") String taskNo,
        @Schema(description = "任务名称") String taskName,
        @Schema(description = "任务终态") String status,
        @Schema(description = "总用例数") Integer totalCount,
        @Schema(description = "通过数") Integer passCount,
        @Schema(description = "失败数") Integer failCount,
        @Schema(description = "跳过数") Integer skipCount,
        @Schema(description = "开始时间") LocalDateTime startTime,
        @Schema(description = "结束时间") LocalDateTime endTime,
        @Schema(description = "执行耗时（毫秒）") Long durationMs,
        @Schema(description = "执行次数") Integer attemptNo
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 兼容历史 11 字段构造，执行次数按首次执行处理
     *
     * @param taskId     任务 ID
     * @param taskNo     任务编号
     * @param taskName   任务名称
     * @param status     任务终态
     * @param totalCount 总用例数
     * @param passCount  通过数
     * @param failCount  失败数
     * @param skipCount  跳过数
     * @param startTime  开始时间
     * @param endTime    结束时间
     * @param durationMs 执行耗时
     */
    public TaskCompletionSnapshot(Long taskId, String taskNo, String taskName, String status,
                                  Integer totalCount, Integer passCount, Integer failCount,
                                  Integer skipCount, LocalDateTime startTime,
                                  LocalDateTime endTime, Long durationMs) {
        this(taskId, taskNo, taskName, status, totalCount, passCount, failCount, skipCount,
                startTime, endTime, durationMs, 1);
    }
}
