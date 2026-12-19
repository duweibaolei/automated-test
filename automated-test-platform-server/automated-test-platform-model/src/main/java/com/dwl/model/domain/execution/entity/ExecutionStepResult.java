package com.dwl.model.domain.execution.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import com.dwl.common.enums.execution.ActionType;
import com.dwl.common.enums.execution.AssertResult;
import com.dwl.common.enums.execution.AssertType;
import com.dwl.common.enums.execution.LocatorStrategy;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 执行步骤结果实体
 * <p>
 * TaskExecution 聚合根内的实体，记录每次执行中每个步骤的详细结果
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("execution_step_result")
@Schema(description = """
        执行步骤结果实体
        
        TaskExecution 聚合根内的实体，记录每次执行中每个步骤的详细结果
        """)
public class ExecutionStepResult extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行记录 ID
     */
    @Schema(description = "执行记录 ID",
            example = "1")
    private Long executionId;

    /**
     * 步骤序号
     */
    @Schema(description = "步骤序号",
            example = "1")
    private Integer stepOrder;

    /**
     * 动作类型
     */
    @Schema(description = "动作类型",
            example = "click",
            implementation = ActionType.class)
    private String actionType;

    /**
     * 断言类型
     */
    @Schema(description = "断言类型",
            example = "visible",
            implementation = AssertType.class)
    private String assertType;

    /**
     * 断言结果
     */
    @Schema(description = "断言结果",
            example = "1",
            implementation = AssertResult.class)
    private Integer assertPassed;

    /**
     * 实际值
     */
    @Schema(description = "实际值")
    private String actualValue;

    /**
     * 步骤耗时
     */
    @Schema(description = "步骤耗时")
    private Long durationMs;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    private String errorMessage;

    /**
     * 使用的定位策略
     */
    @Schema(description = "使用的定位策略",
            example = "primary",
            implementation = LocatorStrategy.class)
    private String locatorUsed;

    /**
     * 工厂方法：创建执行步骤结果
     *
     * @param executionId  执行记录 ID
     * @param stepOrder    步骤序号
     * @param actionType   动作类型
     * @param assertType   断言类型
     * @param assertPassed 断言结果
     * @param actualValue  实际值
     * @param durationMs   步骤耗时
     * @param errorMessage 错误信息
     * @param locatorUsed  定位策略
     * @return 新执行步骤结果
     */
    public static ExecutionStepResult create(Long executionId, Integer stepOrder, String actionType,
                                             String assertType, Integer assertPassed, String actualValue,
                                             Long durationMs, String errorMessage, String locatorUsed) {
        return ExecutionStepResult.builder()
                .executionId(executionId)
                .stepOrder(stepOrder)
                .actionType(actionType)
                .assertType(assertType)
                .assertPassed(assertPassed)
                .actualValue(actualValue)
                .durationMs(durationMs)
                .errorMessage(errorMessage)
                .locatorUsed(locatorUsed)
                .build();
    }

}
