package com.dwl.service.knowledge.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 更新知识库命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "更新知识库命令")
public class UpdateKnowledgeBaseCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 知识库 ID
     */
    @NotNull(message = "知识库 ID 不能为空")
    @Schema(description = "知识库 ID",
            example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Long baseId;

    /**
     * 知识库名称
     */
    @Schema(description = "知识库名称",
            example = "测试知识库")
    private String baseName;

    /**
     * 描述
     */
    @Schema(description = "描述",
            example = "登录与支付模块说明")
    private String description;

    /**
     * 状态：1-启用 0-禁用
     */
    @Schema(description = "状态：1-启用 0-禁用",
            example = "1")
    private Integer status;
}
