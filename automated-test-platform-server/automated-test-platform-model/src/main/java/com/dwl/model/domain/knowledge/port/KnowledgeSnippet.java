package com.dwl.model.domain.knowledge.port;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 知识检索命中片段
 *
 * @param chunkId       切片 ID
 * @param documentId    文档 ID
 * @param documentTitle 文档标题
 * @param content       切片正文
 * @param score         余弦相似度
 * @Author ByDWL
 */
@Schema(description = "知识检索命中片段")
public record KnowledgeSnippet(
        @Schema(description = "切片 ID") Long chunkId,
        @Schema(description = "文档 ID") Long documentId,
        @Schema(description = "文档标题") String documentTitle,
        @Schema(description = "切片正文") String content,
        @Schema(description = "余弦相似度") double score
) {
}
