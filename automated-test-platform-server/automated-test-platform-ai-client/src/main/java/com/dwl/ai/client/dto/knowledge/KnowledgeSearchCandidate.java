package com.dwl.ai.client.dto.knowledge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 知识检索候选
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "知识检索候选")
public class KnowledgeSearchCandidate {

    /**
     * 切片 ID
     */
    @Schema(description = "切片 ID")
    private Long chunkId;

    /**
     * 向量维度
     */
    @Schema(description = "向量维度")
    private Integer dim;

    /**
     * 向量 (小端 float32 字节的 base64)
     */
    @Schema(description = "向量 (小端 float32 字节的 base64)")
    private String embedding;
}
