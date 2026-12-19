package com.dwl.service.system.application.command.gitrepository;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 删除 Git 仓库配置命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除 Git 仓库配置命令")
public class DeleteGitRepositoryCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @NotNull(message = "仓库 ID 不能为空")
    @Schema(description = "仓库 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long repoId;
}
