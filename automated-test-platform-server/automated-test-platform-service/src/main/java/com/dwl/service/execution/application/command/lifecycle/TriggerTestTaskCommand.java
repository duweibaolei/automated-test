package com.dwl.service.execution.application.command.lifecycle;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 触发测试任务命令
 * <p>
 * 仅 pending 任务可触发；触发后为每个关联用例生成一条待执行记录
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        触发测试任务命令
        
        仅 pending 任务可触发；触发后为每个关联用例生成一条待执行记录
        """)
public class TriggerTestTaskCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务 ID
     */
    @Schema(description = "任务 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long taskId;

    /**
     * 本次只触发指定用例，为空时触发全部关联用例
     */
    @Schema(description = "本次只触发指定用例，为空时触发全部关联用例")
    private List<Long> caseIds;
}
