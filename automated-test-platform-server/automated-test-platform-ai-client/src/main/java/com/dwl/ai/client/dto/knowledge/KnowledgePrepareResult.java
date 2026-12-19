package com.dwl.ai.client.dto.knowledge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 知识文档入库准备结果
 * <p>
 * 对齐 AI 服务 app/models/knowledge/result.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        知识文档入库准备结果
        
        对齐 AI 服务 app/models/knowledge/result.py
        """)
public class KnowledgePrepareResult {

    /**
     * 文档内容校验和
     */
    @Schema(description = "文档内容校验和")
    private String documentChecksum;

    /**
     * 文档字符数
     */
    @Schema(description = "文档字符数")
    private Integer charCount;

    /**
     * 切片数量
     */
    @Schema(description = "切片数量")
    private Integer chunkCount;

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
     * 切片列表
     */
    @Schema(description = "切片列表")
    private List<KnowledgeChunkResult> chunks;
}
