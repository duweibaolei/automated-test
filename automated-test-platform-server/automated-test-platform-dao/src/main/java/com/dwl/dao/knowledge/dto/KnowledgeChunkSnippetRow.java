package com.dwl.dao.knowledge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 命中切片正文行
 * <p>
 * 向量检索命中回表时返回的切片正文行，包含切片正文与文档标题，不含向量。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        命中切片正文行
        
        向量检索命中回表时返回的切片正文行，包含切片正文与文档标题，不含向量。
        """)
public class KnowledgeChunkSnippetRow implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 切片 ID
     */
    @Schema(description = "切片 ID")
    private Long chunkId;

    /**
     * 文档 ID
     */
    @Schema(description = "文档 ID")
    private Long docId;

    /**
     * 切片正文
     */
    @Schema(description = "切片正文")
    private String content;

    /**
     * 文档标题
     */
    @Schema(description = "文档标题")
    private String documentTitle;
}