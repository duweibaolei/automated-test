package com.dwl.service.execution.application.query.task;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 任务执行记录列表查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "任务执行记录列表查询")
public class TaskExecutionListQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long taskId;
}
