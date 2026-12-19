package com.dwl.mq.execution.message;

import com.dwl.model.domain.execution.port.result.ExecutionStepData;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行结果步骤消息
 * <p>
 * 跨语言契约：字段命名需与执行节点（Playwright）约定一致
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        执行结果步骤消息
        
        跨语言契约：字段命名需与执行节点（Playwright）约定一致
        """)
public class ExecutionResultStepMessage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 步骤序号
     */
    @Schema(description = "步骤序号")
    private Integer stepOrder;

    /**
     * 动作类型
     */
    @Schema(description = "动作类型")
    private String actionType;

    /**
     * 断言类型
     */
    @Schema(description = "断言类型")
    private String assertType;

    /**
     * 断言结果
     */
    @Schema(description = "断言结果")
    private Integer assertPassed;

    /**
     * 实际值
     */
    @Schema(description = "实际值")
    private String actualValue;

    /**
     * 步骤耗时（毫秒）
     */
    @Schema(description = "步骤耗时（毫秒）")
    private Long durationMs;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    private String errorMessage;

    /**
     * 使用的定位策略
     */
    @Schema(description = "使用的定位策略")
    private String locatorUsed;

    /**
     * 转换为执行域步骤结果数据
     *
     * @return 步骤结果数据
     */
    public ExecutionStepData toData() {
        return new ExecutionStepData(stepOrder, actionType, assertType, assertPassed,
                actualValue, durationMs, errorMessage, locatorUsed);
    }
}
