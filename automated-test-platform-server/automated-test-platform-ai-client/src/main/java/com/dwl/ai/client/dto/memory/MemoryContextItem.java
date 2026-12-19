package com.dwl.ai.client.dto.memory;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 记忆上下文片段
 * <p>
 * 随摘要、风险评估与用例生成请求下发的历史记忆，供 LLM 参考，
 * 与 app/models/memory/context.py 对齐。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        记忆上下文片段
        
        随摘要、风险评估与用例生成请求下发的历史记忆，供 LLM 参考，
        与 app/models/memory/context.py 对齐。
        """)
public class MemoryContextItem {

    /**
     * 记忆 ID
     */
    @Schema(description = "记忆 ID")
    private Long memoryId;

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

    /**
     * 置信度
     */
    @Schema(description = "置信度")
    private BigDecimal confidence;

    /**
     * 余弦相似度
     */
    @Schema(description = "余弦相似度")
    private Double score;
}
