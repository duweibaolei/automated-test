package com.dwl.model.domain.execution.port.result;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 执行步骤结果数据
 * <p>
 * 执行节点回传的单步结果，由 MQ 消费者映射后交给执行域受理
 *
 * @param stepOrder    步骤序号
 * @param actionType   动作类型
 * @param assertType   断言类型
 * @param assertPassed 断言结果：1-通过 0-失败 -1-无断言
 * @param actualValue  实际值
 * @param durationMs   步骤耗时 (毫秒)
 * @param errorMessage 错误信息
 * @param locatorUsed  使用的定位策略
 * @Author ByDWL
 */
@Schema(description = """
        执行步骤结果数据
        
        执行节点回传的单步结果，由 MQ 消费者映射后交给执行域受理
        """)
public record ExecutionStepData(
        @Schema(description = "步骤序号") Integer stepOrder,
        @Schema(description = "动作类型") String actionType,
        @Schema(description = "断言类型") String assertType,
        @Schema(description = "断言结果") Integer assertPassed,
        @Schema(description = "实际值") String actualValue,
        @Schema(description = "步骤耗时（毫秒）") Long durationMs,
        @Schema(description = "错误信息") String errorMessage,
        @Schema(description = "使用的定位策略") String locatorUsed
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
