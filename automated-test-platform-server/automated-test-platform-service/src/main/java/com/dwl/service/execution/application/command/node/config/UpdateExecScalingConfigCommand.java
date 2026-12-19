package com.dwl.service.execution.application.command.node.config;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 更新节点弹性伸缩配置命令
 * <p>
 * 仅维护最小/最大实例数，需满足 0 <= 最小 <= 最大 <= 100
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        更新节点弹性伸缩配置命令
        
        仅维护最小/最大实例数，需满足 0 <= 最小 <= 最大 <= 100
        """)
public class UpdateExecScalingConfigCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 最小实例数
     */
    @NotNull(message = "最小实例数不能为空")
    @Min(value = 0, message = "最小实例数不能小于 0")
    @Max(value = 100, message = "最小实例数不能大于 100")
    @Schema(description = "最小实例数",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer minInstances;

    /**
     * 最大实例数
     */
    @NotNull(message = "最大实例数不能为空")
    @Min(value = 0, message = "最大实例数不能小于 0")
    @Max(value = 100, message = "最大实例数不能大于 100")
    @Schema(description = "最大实例数",
            example = "5",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer maxInstances;
}
