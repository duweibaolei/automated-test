package com.dwl.service.execution.application.query.debug;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单步调试会话详情查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "单步调试会话详情查询")
public class DebugSessionDetailQuery implements Serializable {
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
