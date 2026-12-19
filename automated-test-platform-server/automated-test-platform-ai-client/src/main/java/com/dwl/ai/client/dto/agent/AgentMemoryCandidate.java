package com.dwl.ai.client.dto.agent;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Agent 记忆候选
 * <p>
 * 对齐 AI 服务 app/agents/contracts/memory.py 的 MemoryCandidate。
 * source_id / confidence / hit_count 由 Java 侧决定。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        Agent 记忆候选
        
        对齐 AI 服务 app/agents/contracts/memory.py 的 MemoryCandidate，
        source_id / confidence / hit_count 由 Java 侧决定。
        """)
public class AgentMemoryCandidate {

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
