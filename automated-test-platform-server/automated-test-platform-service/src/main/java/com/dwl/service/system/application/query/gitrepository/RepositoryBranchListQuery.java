package com.dwl.service.system.application.query.gitrepository;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 仓库分支缓存查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = "仓库分支缓存查询")
public class RepositoryBranchListQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID", example = "1")
    @NotNull(message = "仓库 ID 不能为空")
    private Long repoId;
}
