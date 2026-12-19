package com.dwl.service.system.application.query.gitrepository;

import com.dwl.common.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * Git 仓库配置分页查询
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "Git 仓库配置分页查询")
public class GitRepositoryPageQuery extends PageQuery {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库名称 (模糊查询)
     */
    @Schema(description = "仓库名称 (模糊查询)", example = "automated")
    private String repoName;

    /**
     * 状态筛选：1-启用 0-禁用 null-全部
     */
    @Schema(description = "状态筛选：1-启用 0-禁用 null-全部", example = "1")
    private Integer status;
}
