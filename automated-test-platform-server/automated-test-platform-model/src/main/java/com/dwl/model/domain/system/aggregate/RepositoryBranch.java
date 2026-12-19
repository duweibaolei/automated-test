package com.dwl.model.domain.system.aggregate;


import com.baomidou.mybatisplus.annotation.TableName;
import com.dwl.common.ddd.AggregateRoot;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * Git 仓库分支缓存聚合根
 * <p>
 * 缓存远端仓库分支，供分析侧分支下拉与筛选使用。
 * 整表按仓库替换，不承载独立业务规则。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_repository_branch")
@Schema(description = """
        Git 仓库分支缓存聚合根
        
        缓存远端仓库分支，供分析侧分支下拉与筛选使用。
        整表按仓库替换，不承载独立业务规则。
        """)
public class RepositoryBranch extends AggregateRoot<Long> {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID",
            example = "1")
    private Long repositoryId;

    /**
     * 分支名称
     */
    @Schema(description = "分支名称",
            example = "dev")
    private String branchName;

    /**
     * 是否默认分支：1-是 0-否
     */
    @Schema(description = "是否默认分支：1-是 0-否",
            example = "0")
    private Integer isDefault;

    /**
     * 本次同步时间
     */
    @Schema(description = "本次同步时间")
    private LocalDateTime syncedAt;

}
