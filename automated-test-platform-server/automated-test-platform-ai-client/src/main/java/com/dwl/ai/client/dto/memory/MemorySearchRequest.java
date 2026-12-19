package com.dwl.ai.client.dto.memory;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 记忆语义召回请求
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "记忆语义召回请求")
public class MemorySearchRequest {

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
     * 候选记忆列表
     */
    @Schema(description = "候选记忆列表")
    private List<MemorySearchCandidate> candidates;
}
