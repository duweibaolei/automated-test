package com.dwl.service.execution.application.query.debug;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行步骤结果列表查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "执行步骤结果列表查询")
public class ExecutionStepListQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long executionId;
}
