package com.dwl.ai.client.dto.knowledge;

import com.dwl.common.enums.SourceType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 知识文档入库准备请求
 * <p>
 * 对齐 AI 服务 app/models/knowledge/request.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        知识文档入库准备请求
        
        对齐 AI 服务 app/models/knowledge/request.py
        """)
public class KnowledgePrepareRequest {

    /**
     * 知识库 ID
     */
    @Schema(description = "知识库 ID")
    private Long knowledgeBaseId;

    /**
     * 文档 ID
     */
    @Schema(description = "文档 ID")
    private Long documentId;

    /**
     * 文档标题
     */
    @Schema(description = "文档标题")
    private String title = "";

    /**
     * 来源类型
     */
    @Schema(description = "来源类型")
    private String sourceType = SourceType.MANUAL.getCode();

    /**
     * 来源地址
     */
    @Schema(description = "来源地址")
    private String sourceUri = "";

    /**
     * 文档正文
     */
    @Schema(description = "文档正文")
    private String content;
}
