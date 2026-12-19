package com.dwl.service.execution.application.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 任务全局概览视图对象
 * <p>
 * 按任务状态给出全库口径的计数，不受列表分页影响
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        任务全局概览视图对象
        
        按任务状态给出全库口径的计数，不受列表分页影响
        """)
public class TaskOverviewVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务总数
     */
    @Schema(description = "任务总数",
            example = "42")
    private Long total;

    /**
     * 执行中任务数
     */
    @Schema(description = "执行中任务数",
            example = "3")
    private Long running;

    /**
     * 待执行任务数
     */
    @Schema(description = "待执行任务数",
            example = "5")
    private Long pending;

    /**
     * 已完成任务数
     */
    @Schema(description = "已完成任务数",
            example = "30")
    private Long completed;

    /**
     * 失败任务数
     */
    @Schema(description = "失败任务数",
            example = "4")
    private Long failed;
}
