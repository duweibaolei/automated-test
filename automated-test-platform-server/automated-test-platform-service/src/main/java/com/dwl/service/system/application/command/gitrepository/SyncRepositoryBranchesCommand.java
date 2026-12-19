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
 * 同步仓库分支命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "同步仓库分支命令")
public class SyncRepositoryBranchesCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID", example = "1")
    @NotNull(message = "仓库 ID 不能为空")
    private Long repoId;
}
