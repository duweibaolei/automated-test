package com.dwl.model.domain.execution.port.debug;


import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单步调试结果数据
 * <p>
 * 执行节点回传的调试事件数据，事件取值见 DebugEventType；调试结果只更新调试会话，
 * 绝不写入任务执行记录与执行步骤结果
 *
 * @param sessionId    调试会话 ID
 * @param executionId  来源执行记录 ID
 * @param event        调试事件
 * @param stepOrder    当前步骤序号
 * @param screenshot   当前步骤截图（Base64）
 * @param errorMessage 错误信息
 * @Author ByDWL
 */
@Schema(description = """
        单步调试结果数据
        
        执行节点回传的调试事件数据，事件取值见 DebugEventType；调试结果只更新调试会话，
        绝不写入任务执行记录与执行步骤结果
        """)
public record DebugStepResultData(
        @Schema(description = "调试会话 ID") Long sessionId,
        @Schema(description = "来源执行记录 ID") Long executionId,
        @Schema(description = "调试事件") String event,
        @Schema(description = "当前步骤序号") Integer stepOrder,
        @Schema(description = "当前步骤截图（Base64）") String screenshot,
        @Schema(description = "错误信息") String errorMessage
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}
