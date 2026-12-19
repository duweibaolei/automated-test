package com.dwl.service.knowledge.application.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 知识命中视图
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "知识命中视图")
public class KnowledgeSearchHitVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 切片 ID
     */
    @Schema(description = "切片 ID",
            example = "1")
    private Long chunkId;

    /**
     * 文档 ID
     */
    @Schema(description = "文档 ID",
            example = "1")
    private Long documentId;

    /**
     * 文档标题
     */
    @Schema(description = "文档标题",
            example = "登录模块说明")
    private String documentTitle;

    /**
     * 切片正文
     */
    @Schema(description = "切片正文")
    private String content;

    /**
     * 余弦相似度
     */
    @Schema(description = "余弦相似度",
            example = "0.82")
    private Double score;
}
