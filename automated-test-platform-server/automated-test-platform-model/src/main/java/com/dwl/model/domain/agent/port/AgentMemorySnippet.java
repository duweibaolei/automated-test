package com.dwl.model.domain.agent.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * 记忆召回片段
 * <p>
 * 跨域只读视图：其他域通过 {@link AgentMemoryRecallPort} 拿到召回结果，不接触 agent_memory 表
 *
 * @param memoryId     记忆 ID
 * @param memoryType   记忆类型
 * @param sourceType   来源类型
 * @param patternKey   模式键
 * @param patternValue 模式值
 * @param confidence   置信度
 * @param score        余弦相似度
 * @Author ByDWL
 */
@Schema(description = """
        记忆召回片段
        
        跨域只读视图：其他域通过 {@link AgentMemoryRecallPort} 拿到召回结果，不接触 agent_memory 表
        """)
public record AgentMemorySnippet(Long memoryId, String memoryType, String sourceType,
                                 String patternKey, String patternValue,
                                 BigDecimal confidence, double score) {
}
