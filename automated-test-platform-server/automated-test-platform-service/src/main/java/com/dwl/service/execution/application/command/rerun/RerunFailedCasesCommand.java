package com.dwl.service.execution.application.command.rerun;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 重跑失败用例命令
 * <p>
 * 从任务当前执行次数下筛出最终状态为 failed/error 的用例，在同一任务上递增执行次数并只触发
 * 这些用例；传入执行记录 ID 时只重跑该记录对应的失败用例。执行节点以整条用例为粒度，
 * 因此失败步骤重跑等价于重跑失败步骤所属的用例
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        重跑失败用例命令
        
        从任务当前执行次数下筛出最终状态为 failed/error 的用例，在同一任务上递增执行次数并只触发
        这些用例；传入执行记录 ID 时只重跑该记录对应的失败用例。执行节点以整条用例为粒度，
        因此失败步骤重跑等价于重跑失败步骤所属的用例
        """)
public class RerunFailedCasesCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 源任务 ID
     */
    @Schema(description = "源任务 ID",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long taskId;

    /**
     * 指定的执行记录 ID，为空时重跑全部失败用例
     */
    @Schema(description = "指定的执行记录 ID，为空时重跑全部失败用例")
    private Long executionId;
}
