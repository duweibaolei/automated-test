package com.dwl.ai.client.dto.knowledge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 知识检索结果
 * <p>
 * 对齐 AI 服务 app/models/knowledge/result.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        知识检索结果
        
        对齐 AI 服务 app/models/knowledge/result.py
        """)
public class KnowledgeSearchResult {

    /**
     * 命中列表
     */
    @Schema(description = "命中列表")
    private List<KnowledgeSearchHit> hits;

    /**
     * 参与打分的候选数量
     */
    @Schema(description = "参与打分的候选数量")
    private Integer scoredCount;

    /**
     * 实际使用的向量模型
     */
    @Schema(description = "实际使用的向量模型")
    private String embeddingModel;
}
