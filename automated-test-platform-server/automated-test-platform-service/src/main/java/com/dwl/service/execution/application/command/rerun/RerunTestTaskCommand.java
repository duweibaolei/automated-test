package com.dwl.service.execution.application.command.rerun;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 重新执行测试任务命令
 * <p>
 * 仅已完成或执行失败的任务可重新执行；重跑在原任务上递增执行次数并生成新一轮执行记录，
 * 完成后追加一份新报告，历史执行记录与报告全部保留
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        重新执行测试任务命令
        
        仅已完成或执行失败的任务可重新执行；重跑在原任务上递增执行次数并生成新一轮执行记录，
        完成后追加一份新报告，历史执行记录与报告全部保留
        """)
public class RerunTestTaskCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 源任务 ID
     */
    @Schema(description = "源任务 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long taskId;
}
