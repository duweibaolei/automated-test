package com.dwl.mq.execution.message;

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

/**
 * 单步调试控制指令消息
 * <p>
 * 跨语言契约：字段命名需与执行节点（Playwright）约定一致；command 取 NEXT/CONTINUE/STOP
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        单步调试控制指令消息
        
        跨语言契约：字段命名需与执行节点（Playwright）约定一致；command 取 NEXT/CONTINUE/STOP
        """)
public class DebugControlMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 调试会话 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "调试会话 ID",
            type = "string")
    private Long sessionId;

    /**
     * 来源执行记录 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "来源执行记录 ID",
            type = "string")
    private Long executionId;

    /**
     * 控制指令
     */
    @Schema(description = "控制指令",
            example = "NEXT")
    private String command;

    /**
     * 发送时间
     */
    @Schema(description = "发送时间")
    private LocalDateTime sentAt;
}
