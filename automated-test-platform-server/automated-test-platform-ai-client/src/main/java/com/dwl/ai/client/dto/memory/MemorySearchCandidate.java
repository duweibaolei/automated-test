package com.dwl.ai.client.dto.memory;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 记忆检索候选
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "记忆检索候选")
public class MemorySearchCandidate {

    /**
     * 记忆 ID
     */
    @Schema(description = "记忆 ID")
    private Long memoryId;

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
