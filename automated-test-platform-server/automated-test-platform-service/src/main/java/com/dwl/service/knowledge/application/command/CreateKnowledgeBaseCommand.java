package com.dwl.service.knowledge.application.command;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 创建知识库命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "创建知识库命令")
public class CreateKnowledgeBaseCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 知识库编码
     */
    @NotBlank(message = "知识库编码不能为空")
    @Schema(description = "知识库编码",
            example = "test-docs",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String baseCode;

    /**
     * 知识库名称
     */
    @NotBlank(message = "知识库名称不能为空")
    @Schema(description = "知识库名称",
            example = "测试知识库",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String baseName;

    /**
     * 描述
     */
    @Schema(description = "描述",
            example = "登录与支付模块说明")
    private String description;
}
