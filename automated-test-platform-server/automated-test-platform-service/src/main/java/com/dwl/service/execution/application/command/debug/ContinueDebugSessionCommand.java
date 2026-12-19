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
 * 单步调试继续命令
 * <p>
 * 仅 PAUSED 会话可执行，恢复运行并让节点不再暂停，跑完剩余步骤
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        单步调试继续命令
        
        仅 PAUSED 会话可执行，恢复运行并让节点不再暂停，跑完剩余步骤
        """)
public class ContinueDebugSessionCommand implements Serializable {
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
