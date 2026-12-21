package com.dwl.model.domain.agent.aggregate;

import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import com.dwl.common.enums.agent.AgentMemorySourceType;
import com.dwl.common.enums.agent.ConversationRole;
import com.dwl.model.domain.agent.entity.AgentToolCall;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Agent 对话记录聚合根
 * <p>
 * 智能体域的聚合根，记录 Agent 与用户之间的对话历史。
 * 包含：会话 ID、编排运行 ID、角色、消息内容、Agent 类型、子 Agent 结果、模型版本、Token 使用量、工具调用记录。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("agent_conversation")
@Schema(description = """
        Agent 对话记录聚合根
        
        智能体域的聚合根，记录 Agent 与用户之间的对话历史。
        包含：会话 ID、编排运行 ID、角色、消息内容、Agent 类型、子 Agent 结果、模型版本、Token 使用量、工具调用记录。
        """)
public class AgentConversation extends AggregateRoot<Long> {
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
            example = "RUN-20261112-0001")
    private String runId;

    /**
     * 角色
     */
    @Schema(description = "角色",
            example = "user",
            implementation = ConversationRole.class)
    private String role;

    /**
     * 消息内容
     */
    @Schema(description = "消息内容")
    private String content;

    /**
     * Agent 类型
     */
    @Schema(description = "Agent 类型",
            example = "risk_analysis",
            implementation = AgentMemorySourceType.class)
    private String agentType;

    /**
     * 子 Agent 结果
     */
    @Schema(description = "子 Agent 结果")
    private String subResults;

    /**
     * LLM 模型版本
     */
    @Schema(description = "LLM 模型版本",
            example = "gpt-4o")
    private String modelVersion;

    /**
     * Token 使用量
     */
    @Schema(description = "Token 使用量")
    private String tokenUsage;

    /**
     * 工具调用记录列表
     */
    @Schema(description = "工具调用记录列表")
    @Builder.Default
    private transient List<AgentToolCall> toolCalls = new ArrayList<>();

    /* ================================================================
     * 业务方法
     * ================================================================ */

    /**
     * 工厂方法：创建 Agent 对话记录
     *
     * @param sessionId    会话 ID
     * @param runId        编排运行 ID
     * @param role         角色
     * @param content      消息内容
     * @param agentType    Agent 类型
     * @param modelVersion LLM 模型版本
     * @param tokenUsage   Token 使用量
     * @return 新 Agent 对话记录
     */
    public static AgentConversation create(String sessionId, String runId, String role, String content, String agentType,
                                           String modelVersion, String tokenUsage) {
        return AgentConversation.builder()
                .sessionId(sessionId).runId(runId).role(role).content(content).agentType(agentType)
                .modelVersion(modelVersion).tokenUsage(tokenUsage).toolCalls(new ArrayList<>()).build();
    }

    /**
     * 创建用户消息
     *
     * @param sessionId    会话 ID
     * @param runId        编排运行 ID
     * @param content      消息内容
     * @param agentType    Agent 类型
     * @param modelVersion LLM 模型版本
     * @param tokenUsage   Token 使用量
     * @return 用户对话记录
     */
    public static AgentConversation createUserMessage(String sessionId, String runId, String content, String agentType,
                                                      String modelVersion, String tokenUsage) {
        return create(sessionId, runId, ConversationRole.USER.getCode(), content, agentType, modelVersion, tokenUsage);
    }

    /**
     * 创建 Agent 回复消息
     *
     * @param sessionId    会话 ID
     * @param runId        编排运行 ID
     * @param content      消息内容
     * @param agentType    Agent 类型
     * @param modelVersion LLM 模型版本
     * @param tokenUsage   Token 使用量
     * @return Agent 对话记录
     */
    public static AgentConversation createAgentMessage(String sessionId, String runId, String content, String agentType,
                                                       String modelVersion, String tokenUsage) {
        return create(sessionId, runId, ConversationRole.AGENT.getCode(), content, agentType, modelVersion, tokenUsage);
    }

    /**
     * 创建总 Agent 编排消息
     *
     * @param sessionId    会话 ID
     * @param runId        编排运行 ID
     * @param content      消息内容
     * @param agentType    Agent 类型
     * @param modelVersion LLM 模型版本
     * @param tokenUsage   Token 使用量
     * @return 总 Agent 编排对话记录
     */
    public static AgentConversation createMasterMessage(String sessionId, String runId, String content, String agentType,
                                                        String modelVersion, String tokenUsage) {
        return create(sessionId, runId, ConversationRole.MASTER.getCode(), content, agentType, modelVersion, tokenUsage);
    }

    /**
     * 添加工具调用记录
     *
     * @param toolName     工具名称
     * @param inputHash    输入哈希
     * @param outputHash   输出哈希
     * @param latencyMs    耗时（毫秒）
     * @param status       状态
     * @param errorMessage 错误信息
     */
    public void addToolCall(String toolName, String inputHash, String outputHash, Integer latencyMs, String status, String errorMessage) {
        this.toolCalls.add(AgentToolCall.create(this.sessionId, this.agentType, toolName, inputHash, outputHash, latencyMs, status, errorMessage));
    }

    /**
     * 获取工具调用列表
     *
     * @return 不可变工具调用列表
     */
    public List<AgentToolCall> getToolCalls() {
        return Collections.unmodifiableList(this.toolCalls);
    }

    /**
     * 判断是否为用户消息
     *
     * @return 为用户消息时返回 true
     */
    public boolean isUserMessage() {
        return ConversationRole.USER.getCode().equals(this.role);
    }

    /**
     * 判断是否为 Agent 消息
     *
     * @return 为 Agent 消息时返回 true
     */
    public boolean isAgentMessage() {
        return ConversationRole.AGENT.getCode().equals(this.role);
    }

}