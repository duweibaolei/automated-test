package com.dwl.service.knowledge.application.query;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 知识库详情查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "知识库详情查询")
public class KnowledgeBaseDetailQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 知识库 ID
     */
    @Schema(description = "知识库 ID",
            example = "1")
    private Long baseId;
}
