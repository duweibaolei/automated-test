package com.dwl.ai.client.dto.memory;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 记忆召回命中
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "记忆召回命中")
public class MemorySearchHit {

    /**
     * 记忆 ID
     */
    @Schema(description = "记忆 ID")
    private Long memoryId;

    /**
     * 余弦相似度
     */
    @Schema(description = "余弦相似度")
    private Double score;
}
