package com.dwl.ai.client.dto.knowledge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 知识检索请求
 * <p>
 * 对齐 AI 服务 app/models/knowledge/request.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        知识检索请求
        
        对齐 AI 服务 app/models/knowledge/request.py
        """)
public class KnowledgeSearchRequest {

    /**
     * 查询文本
     */
    @Schema(description = "查询文本")
    private String query;

    /**
     * 返回条数上限
     */
    @Schema(description = "返回条数上限")
    private Integer topK;

    /**
     * 相似度阈值
     */
    @Schema(description = "相似度阈值")
    private Double threshold;

    /**
     * 期望向量模型
     */
    @Schema(description = "期望向量模型")
    private String embeddingModel = "";

    /**
     * 候选切片列表
     */
    @Schema(description = "候选切片列表")
    private List<KnowledgeSearchCandidate> candidates;
}
