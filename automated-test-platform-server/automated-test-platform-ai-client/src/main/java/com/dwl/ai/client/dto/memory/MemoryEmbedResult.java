package com.dwl.ai.client.dto.memory;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 记忆文本向量化结果
 * <p>
 * 对齐 AI 服务 app/models/memory/result.py
 * vectors 为小端 float32 字节的 base64
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        记忆文本向量化结果
        
        对齐 AI 服务 app/models/memory/result.py
        vectors 为小端 float32 字节的 base64
        """)
public class MemoryEmbedResult {

    /**
     * 向量模型
     */
    @Schema(description = "向量模型")
    private String embeddingModel;

    /**
     * 向量维度
     */
    @Schema(description = "向量维度")
    private Integer dim;

    /**
     * 与输入同序的向量
     */
    @Schema(description = "与输入同序的向量")
    private List<String> vectors;
}
