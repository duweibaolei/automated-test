package com.dwl.service.agent.application.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Agent 运行结果视图对象
 * <p>
 * 字段与 AI 服务 AgentRunResult 对齐；子任务结果保留原始 JSON 结构
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        Agent 运行结果视图对象
        
        字段与 AI 服务 AgentRunResult 对齐；子任务结果保留原始 JSON 结构
        """)
public class AgentRunResultVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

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
     * 运行状态：running/success/partial/failed
     */
    @Schema(description = "运行状态：running/success/partial/failed",
            example = "success")
    private String status;

    /**
     * 确定性摘要文本
     */
    @Schema(description = "确定性摘要文本")
    private String summary;

    /**
     * 识别出的意图
     */
    @Schema(description = "识别出的意图")
    private List<String> intents;

    /**
     * 子任务结果
     */
    @Schema(description = "子任务结果")
    private List<Map<String, Object>> results;

    /**
     * 错误列表
     */
    @Schema(description = "错误列表")
    private List<AgentRunErrorVO> errors;

    /**
     * 记忆候选
     */
    @Schema(description = "记忆候选")
    private List<AgentMemoryCandidateVO> memoryCandidates;

    /**
     * 工具调用留痕
     */
    @Schema(description = "工具调用留痕")
    private List<AgentToolCallVO> toolCalls;

    /**
     * 总耗时（毫秒）
     */
    @Schema(description = "总耗时（毫秒）")
    private Integer elapsedMs;

    /**
     * LLM 模型版本
     */
    @Schema(description = "LLM 模型版本")
    private String modelVersion;

    /**
     * Agent 子任务错误视图对象
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Agent 子任务错误视图对象")
    public static class AgentRunErrorVO implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 错误码
         */
        @Schema(description = "错误码")
        private String code;

        /**
         * 错误信息
         */
        @Schema(description = "错误信息")
        private String message;

        /**
         * 是否可重试
         */
        @Schema(description = "是否可重试")
        private Boolean retryable;
    }

    /**
     * Agent 记忆候选视图对象
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Agent 记忆候选视图对象")
    public static class AgentMemoryCandidateVO implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 记忆类型
         */
        @Schema(description = "记忆类型")
        private String memoryType;

        /**
         * 来源类型
         */
        @Schema(description = "来源类型")
        private String sourceType;

        /**
         * 模式键
         */
        @Schema(description = "模式键")
        private String patternKey;

        /**
         * 模式值
         */
        @Schema(description = "模式值")
        private String patternValue;
    }

    /**
     * Agent 工具调用留痕视图对象
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Agent 工具调用留痕视图对象")
    public static class AgentToolCallVO implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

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
}
