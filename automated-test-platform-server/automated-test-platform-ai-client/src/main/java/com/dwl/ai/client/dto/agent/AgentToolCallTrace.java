package com.dwl.ai.client.dto.agent;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Agent 工具调用留痕
 * <p>
 * 对齐 AI 服务 app/agents/contracts/memory.py 的 ToolCallRecord，按 runId 串联一次编排。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        Agent 工具调用留痕
        
        对齐 AI 服务 app/agents/contracts/memory.py 的 ToolCallRecord，按 runId 串联一次编排。
        """)
public class AgentToolCallTrace {

    /**
     * 编排运行 ID
     */
    @Schema(description = "编排运行 ID")
    private String runId;

    /**
     * 会话 ID
     */
    @Schema(description = "会话 ID")
    private String sessionId;

    /**
     * Agent 类型
     */
    @Schema(description = "Agent 类型")
    private String agentType;

    /**
     * 工具名称
     */
    @Schema(description = "工具名称")
    private String toolName;

    /**
     * 输入哈希
     */
    @Schema(description = "输入哈希")
    private String inputHash;

    /**
     * 输出哈希
     */
    @Schema(description = "输出哈希")
    private String outputHash;

    /**
     * 耗时（毫秒）
     */
    @Schema(description = "耗时（毫秒）")
    private Integer latencyMs;

    /**
     * 调用状态
     */
    @Schema(description = "调用状态")
    private String status;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    private String errorMessage;
}
