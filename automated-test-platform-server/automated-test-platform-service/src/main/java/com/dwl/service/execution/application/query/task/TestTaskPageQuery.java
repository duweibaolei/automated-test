package com.dwl.service.execution.application.query.task;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 测试任务分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "测试任务分页查询")
public class TestTaskPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务编号或名称关键字
     */
    @Schema(description = "任务编号或名称关键字",
            example = "登录")
    private String keyword;

    /**
     * 任务状态
     */
    @Schema(description = "任务状态",
            example = "pending")
    private String status;

    /**
     * 触发来源
     */
    @Schema(description = "触发来源",
            example = "manual")
    private String triggerSource;
}
