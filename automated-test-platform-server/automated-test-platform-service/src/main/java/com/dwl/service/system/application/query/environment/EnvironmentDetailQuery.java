package com.dwl.service.system.application.query.environment;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 环境详情查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "环境详情查询")
public class EnvironmentDetailQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 环境 ID
     */
    @NotNull(message = "环境 ID 不能为空")
    @Schema(description = "环境 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long envId;
}
