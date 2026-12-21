package com.dwl.dao.knowledge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 检索候选行
 * <p>
 * 向量检索返回的候选切片行，只包含向量维度与字节，不含正文。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        检索候选行
        
        向量检索返回的候选切片行，只包含向量维度与字节，不含正文。
        """)
public class KnowledgeCandidateRow implements Serializable {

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
     * 向量维度
     */
    @Schema(description = "向量维度")
    private Integer dim;

    /**
     * 向量字节
     */
    @Schema(description = "向量字节")
    private byte[] embedding;
}