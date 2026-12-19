package com.dwl.ai.client.dto.knowledge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 知识检索命中
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "知识检索命中")
public class KnowledgeSearchHit {

    /**
     * 切片 ID
     */
    @Schema(description = "切片 ID")
    private Long chunkId;

    /**
     * 余弦相似度
     */
    @Schema(description = "余弦相似度")
    private Double score;
}
