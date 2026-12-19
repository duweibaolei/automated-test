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
 * 知识库分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "知识库分页查询")
public class KnowledgeBasePageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 知识库编码（模糊）
     */
    @Schema(description = "知识库编码（模糊）")
    private String baseCode;

    /**
     * 知识库名称（模糊）
     */
    @Schema(description = "知识库名称（模糊）")
    private String baseName;

    /**
     * 状态：1-启用 0-禁用
     */
    @Schema(description = "状态：1-启用 0-禁用")
    private Integer status;
}
