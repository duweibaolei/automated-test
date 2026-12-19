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
 * 创建单步调试会话命令
 * <p>
 * 调用方只给出源执行记录 ID，任务、用例、环境、节点与步骤总数一律由后端从执行记录推导
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        创建单步调试会话命令
        
        调用方只给出源执行记录 ID，任务、用例、环境、节点与步骤总数一律由后端从执行记录推导
        """)
public class CreateDebugSessionCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 来源执行记录 ID
     */
    @NotNull(message = "来源执行记录ID不能为空")
    @Schema(description = "来源执行记录 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long executionId;
}
