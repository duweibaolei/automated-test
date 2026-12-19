package com.dwl.model.domain.agent.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.Entity;
import com.dwl.common.enums.agent.AgentMemorySourceType;
import com.dwl.common.enums.agent.ToolCallStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * Agent 工具调用记录实体
 * <p>
 * AgentConversation 聚合根内的实体，记录 Agent 对工具的调用情况，用于审计和优化
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("agent_tool_call")
@Schema(description = """
        Agent 工具调用记录实体
        
        AgentConversation 聚合根内的实体，记录 Agent 对工具的调用情况，用于审计和优化
        """)
public class AgentToolCall extends Entity<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 会话 ID
     */
    @Schema(description = "会话 ID",
            example = "CA-20260704-0001")
    private String sessionId;

    /**
     * 编排运行 ID
     */
    @Schema(description = "编排运行 ID(一次总 Agent 编排)",
            example = "run_3f2504e04f8911d39a0c0305e82c3301")
    private String runId;

    /**
     * Agent 类型
     */
    @Schema(description = "Agent 类型",
            example = "risk_analysis",
            implementation = AgentMemorySourceType.class)
    private String agentType;

    /**
     * 工具名称
     */
    @Schema(description = "工具名称",
            example = "git_diff")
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
    @Schema(description = "耗时",
            example = "1500")
    private Integer latencyMs;

    /**
     * 状态
     */
    @Schema(description = "状态",
            example = "success",
            implementation = ToolCallStatus.class)
    private String status;

    /**
     * 错误信息
     */
    @Schema(description = "错误信息")
    private String errorMessage;

    /**
     * 更新时间
     */

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建工具调用记录
     *
     * @param sessionId    会话 ID
     * @param agentType    Agent 类型
     * @param toolName     工具名称
     * @param inputHash    输入哈希
     * @param outputHash   输出哈希
     * @param latencyMs    耗时（毫秒）
     * @param status       状态
     * @param errorMessage 错误信息
     * @return 新工具调用记录
     */
    public static AgentToolCall create(String sessionId, String agentType, String toolName, String inputHash,
                                       String outputHash, Integer latencyMs, String status, String errorMessage) {
        return create(null, sessionId, agentType, toolName, inputHash, outputHash, latencyMs, status, errorMessage);
    }

    /**
     * 工厂方法：创建带编排运行 ID 的工具调用记录
     *
     * @param runId        编排运行 ID
     * @param sessionId    会话 ID
     * @param agentType    Agent 类型
     * @param toolName     工具名称
     * @param inputHash    输入哈希
     * @param outputHash   输出哈希
     * @param latencyMs    耗时（毫秒）
     * @param status       状态
     * @param errorMessage 错误信息
     * @return 新工具调用记录
     */
    public static AgentToolCall create(String runId, String sessionId, String agentType, String toolName,
                                       String inputHash, String outputHash, Integer latencyMs, String status,
                                       String errorMessage) {
        return AgentToolCall.builder()
                .runId(runId).sessionId(sessionId).agentType(agentType).toolName(toolName).inputHash(inputHash)
                .outputHash(outputHash).latencyMs(latencyMs).status(status).errorMessage(errorMessage).build();
    }

    /**
     * 创建成功工具调用
     *
     * @param sessionId  会话 ID
     * @param agentType  Agent 类型
     * @param toolName   工具名称
     * @param inputHash  输入哈希
     * @param outputHash 输出哈希
     * @param latencyMs  耗时（毫秒）
     * @return 成功的工具调用记录
     */
    public static AgentToolCall createSuccess(String sessionId, String agentType, String toolName, String inputHash,
                                              String outputHash, Integer latencyMs) {
        return create(sessionId, agentType, toolName, inputHash, outputHash, latencyMs,
                ToolCallStatus.SUCCESS.getCode(), null);
    }

    /**
     * 创建失败工具调用
     *
     * @param sessionId    会话 ID
     * @param agentType    Agent 类型
     * @param toolName     工具名称
     * @param inputHash    输入哈希
     * @param latencyMs    耗时（毫秒）
     * @param errorMessage 错误信息
     * @return 失败的工具调用记录
     */
    public static AgentToolCall createFailed(String sessionId, String agentType, String toolName, String inputHash,
                                             Integer latencyMs, String errorMessage) {
        return create(sessionId, agentType, toolName, inputHash, null, latencyMs,
                ToolCallStatus.FAILED.getCode(), errorMessage);
    }

    /**
     * 创建超时工具调用
     *
     * @param sessionId 会话 ID
     * @param agentType Agent 类型
     * @param toolName  工具名称
     * @param inputHash 输入哈希
     * @param latencyMs 耗时（毫秒）
     * @return 超时的工具调用记录
     */
    public static AgentToolCall createTimeout(String sessionId, String agentType, String toolName, String inputHash,
                                              Integer latencyMs) {
        return create(sessionId, agentType, toolName, inputHash, null, latencyMs,
                ToolCallStatus.TIMEOUT.getCode(), "工具调用超时");
    }

    /**
     * 判断是否成功
     *
     * @return 调用成功时返回 true
     */
    public boolean isSuccess() {
        return ToolCallStatus.isSuccess(this.status);
    }

    /**
     * 判断是否失败
     *
     * @return 调用失败时返回 true
     */
    public boolean isFailed() {
        return ToolCallStatus.isFailed(this.status);
    }

}
