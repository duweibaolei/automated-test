package com.dwl.ai.client.dto.knowledge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 知识上下文片段
 * <p>
 * 随摘要、风险评估与用例生成请求下发的检索命中片段，供 LLM 做参考，
 * 与 app/models/knowledge/context.py 对齐。
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        知识上下文片段
        
        随摘要、风险评估与用例生成请求下发的检索命中片段，供 LLM 做参考，
        与 app/models/knowledge/context.py 对齐
        """)
public class KnowledgeContextItem {

    /**
     * 切片 ID
     */
    @Schema(description = "切片 ID")
    private Long chunkId;

    /**
     * 文档 ID
     */
    @Schema(description = "文档 ID")
    private Long documentId;

    /**
     * 文档标题
     */
    @Schema(description = "文档标题")
    private String documentTitle;

    /**
     * 切片正文
     */
    @Schema(description = "切片正文")
    private String content;

    /**
     * 余弦相似度
     */
    @Schema(description = "余弦相似度")
    private Double score;
}
