package com.dwl.service.execution.application.command.task;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 删除测试任务命令
 * <p>
 * 删除为逻辑删除，已删除任务不再出现在列表与详情中
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        删除测试任务命令
        
        删除为逻辑删除，已删除任务不再出现在列表与详情中
        """)
public class DeleteTestTaskCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long taskId;
}
