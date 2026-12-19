package com.dwl.service.execution.application.vo.execution;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.execution.aggregate.TaskExecution;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 任务执行记录视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = TaskExecution.class, includeSuperclass = false,
        exclude = {"attemptNo", "stepResults"})
@Schema(description = "任务执行记录视图对象")
public class TaskExecutionVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID")
    private Long id;

    /**
     * 用例编号
     */
    @Schema(description = "用例编号")
    private String caseNo;

    /**
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String caseName;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
