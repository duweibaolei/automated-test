package com.dwl.service.execution.application.command.debug.expire;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 过期单步调试会话命令
 * <p>
 * 由超时看门狗在判定暂停超时、运行失联或硬过期后发出
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        过期单步调试会话命令
        
        由超时看门狗在判定暂停超时、运行失联或硬过期后发出
        """)
public class ExpireDebugSessionCommand implements Serializable {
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
