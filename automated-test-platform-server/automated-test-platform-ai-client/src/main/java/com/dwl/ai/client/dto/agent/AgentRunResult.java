package com.dwl.ai.client.dto.agent;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * Agent 运行结果
 * <p>
 * 对齐 AI 服务 app/agents/contracts/result.py 的 AgentRunResult。
 * 子任务结果使用 Map 承接各能力的强类型 JSON，便于原样序列化到 sub_results。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        Agent 运行结果
        
        对齐 AI 服务 app/agents/contracts/result.py 的 AgentRunResult。
        子任务结果使用 Map 承接各能力的强类型 JSON，便于原样序列化到 sub_results。
        """)
public class AgentRunResult {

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
    @Schema(description = "运行状态：running/success/partial/failed")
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
    private List<AgentRunError> errors;

    /**
     * 记忆候选
     */
    @Schema(description = "记忆候选")
    private List<AgentMemoryCandidate> memoryCandidates;

    /**
     * 工具调用留痕
     */
    @Schema(description = "工具调用留痕")
    private List<AgentToolCallTrace> toolCalls;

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
}
