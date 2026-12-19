package com.dwl.service.knowledge.application.query;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 知识检索查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "知识检索查询")
public class KnowledgeSearchQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 知识库 ID，为空表示检索全部启用知识库
     */
    @Schema(description = "知识库 ID，为空表示检索全部启用知识库",
            example = "1")
    private Long baseId;

    /**
     * 查询文本
     */
    @NotBlank(message = "查询文本不能为空")
    @Schema(description = "查询文本",
            example = "登录失败如何排查",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String query;

    /**
     * 返回条数上限，为空使用配置默认值
     */
    @Schema(description = "返回条数上限，为空使用配置默认值",
            example = "5")
    private Integer topK;
}
