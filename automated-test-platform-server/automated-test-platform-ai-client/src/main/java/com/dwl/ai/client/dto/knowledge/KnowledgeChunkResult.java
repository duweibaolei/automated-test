package com.dwl.ai.client.dto.knowledge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 知识切片结果
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "知识切片结果")
public class KnowledgeChunkResult {

    /**
     * 切片序号
     */
    @Schema(description = "切片序号")
    private Integer chunkIndex;

    /**
     * 切片文本
     */
    @Schema(description = "切片文本")
    private String content;

    /**
     * 切片内容校验和
     */
    @Schema(description = "切片内容校验和")
    private String contentChecksum;

    /**
     * 切片向量 (小端 float32 字节的 base64)
     */
    @Schema(description = "切片向量 (小端 float32 字节的 base64)")
    private String embedding;
}
