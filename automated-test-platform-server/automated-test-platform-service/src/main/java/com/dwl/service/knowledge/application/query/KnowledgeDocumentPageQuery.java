package com.dwl.service.knowledge.application.query;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 知识文档分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "知识文档分页查询")
public class KnowledgeDocumentPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 知识库 ID
     */
    @Schema(description = "知识库 ID",
            example = "1")
    private Long baseId;

    /**
     * 状态：0-待处理 1-处理中 2-已就绪 3-失败
     */
    @Schema(description = "状态：0-待处理 1-处理中 2-已就绪 3-失败")
    private Integer status;
}
