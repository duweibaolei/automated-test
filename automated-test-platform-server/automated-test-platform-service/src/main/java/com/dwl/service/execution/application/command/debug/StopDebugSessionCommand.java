package com.dwl.service.execution.application.command.debug;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 停止单步调试会话命令
 * <p>
 * 用户主动终止会话，CREATED / RUNNING / PAUSED 均可停止
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        停止单步调试会话命令
        
        用户主动终止会话，CREATED / RUNNING / PAUSED 均可停止
        """)
public class StopDebugSessionCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 调试会话 ID
     */
    @NotNull(message = "调试会话ID不能为空")
    @Schema(description = "调试会话 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long sessionId;
}
