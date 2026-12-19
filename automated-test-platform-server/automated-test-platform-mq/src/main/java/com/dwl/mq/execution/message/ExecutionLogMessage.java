package com.dwl.mq.execution.message;

import com.dwl.model.domain.execution.port.execution.ExecutionLogEntry;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行过程日志消息
 * <p>
 * 跨语言契约：字段命名需与执行节点（log-publisher）约定一致
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        执行过程日志消息
        
        跨语言契约：字段命名需与执行节点（log-publisher）约定一致
        """)
public class ExecutionLogMessage implements Serializable {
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
    @Schema(description = "日志级别")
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

    /**
     * 转换为执行日志条目
     *
     * @return 日志条目
     */
    public ExecutionLogEntry toEntry() {
        return new ExecutionLogEntry(executionId, seq, time, level, message, stepOrder, caseNo);
    }
}
