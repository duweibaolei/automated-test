package com.dwl.service.knowledge.application.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 知识检索视图
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "知识检索视图")
public class KnowledgeSearchVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 查询文本
     */
    @Schema(description = "查询文本")
    private String query;

    /**
     * 命中列表
     */
    @Schema(description = "命中列表")
    private List<KnowledgeSearchHitVO> hits;

    /**
     * 命中数量
     */
    @Schema(description = "命中数量",
            example = "3")
    private Integer count;
}
