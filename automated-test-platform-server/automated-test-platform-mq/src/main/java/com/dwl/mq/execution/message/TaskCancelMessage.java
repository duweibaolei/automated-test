package com.dwl.mq.execution.message;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 任务取消指令消息
 * <p>
 * 跨语言契约：雪花 ID 超出 JS Number 精度，两个 ID 字段都以字符串下发，
 * 执行节点按字符串比较，避免 19 位 ID 在节点侧被取整后匹配失败
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        任务取消指令消息
        
        跨语言契约：雪花 ID 超出 JS Number 精度，两个 ID 字段都以字符串下发，
        执行节点按字符串比较
        """)
public class TaskCancelMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID，字符串形式下发
     */
    @Schema(description = "任务 ID，字符串形式下发",
            example = "2133620277064216578")
    private String taskId;

    /**
     * 执行记录 ID，字符串形式下发
     */
    @Schema(description = "执行记录 ID，字符串形式下发",
            example = "2133620277064216578")
    private String executionId;

    /**
     * 取消原因，仅用于节点日志
     */
    @Schema(description = "取消原因，仅用于节点日志")
    private String reason;

    /**
     * 请求时间，ISO-8601 文本
     */
    @Schema(description = "请求时间，ISO-8601 文本")
    private String requestedAt;

    /**
     * 由雪花 ID 构造取消指令消息
     * <p>
     * 显式转字符串，不复用通用 Long 序列化，避免序列化配置变化后回退为数值
     *
     * @param taskId      任务 ID
     * @param executionId 执行记录 ID
     * @param reason      取消原因
     * @return 取消指令消息
     */
    public static TaskCancelMessage of(Long taskId, Long executionId, String reason) {
        return TaskCancelMessage.builder()
                .taskId(String.valueOf(taskId))
                .executionId(String.valueOf(executionId))
                .reason(reason)
                .requestedAt(LocalDateTime.now().toString())
                .build();
    }
}
