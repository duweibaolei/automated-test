package com.dwl.ai.client.dto.memory;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 记忆语义召回结果
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "记忆语义召回结果")
public class MemorySearchResult {

    /**
     * 命中列表，按相似度降序
     */
    @Schema(description = "命中列表，按相似度降序")
    private List<MemorySearchHit> hits;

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
