package com.dwl.service.system.application.query.gitrepository;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * Git 仓库配置详情查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "Git 仓库配置详情查询")
public class GitRepositoryDetailQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @NotNull(message = "仓库 ID 不能为空")
    @Schema(description = "仓库 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long repoId;
}
