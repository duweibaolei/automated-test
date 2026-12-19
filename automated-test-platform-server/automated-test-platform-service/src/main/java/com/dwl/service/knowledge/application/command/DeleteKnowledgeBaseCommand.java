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
 * 删除知识库命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除知识库命令")
public class DeleteKnowledgeBaseCommand implements Serializable {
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
}
