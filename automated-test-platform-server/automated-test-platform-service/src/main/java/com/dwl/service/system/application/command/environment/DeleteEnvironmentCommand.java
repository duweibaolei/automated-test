package com.dwl.service.system.application.command.environment;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 删除环境命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除环境命令")
public class DeleteEnvironmentCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 环境 ID
     */
    @NotNull(message = "环境 ID 不能为空")
    @Schema(description = "环境 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long envId;
}
