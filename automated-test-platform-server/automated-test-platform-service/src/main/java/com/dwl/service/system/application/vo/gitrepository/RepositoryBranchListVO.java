package com.dwl.service.system.application.vo.gitrepository;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 仓库分支缓存视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "仓库分支缓存视图对象")
public class RepositoryBranchListVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分支列表，默认分支置顶
     */
    @Schema(description = "分支列表，默认分支置顶")
    private List<RepositoryBranchVO> branches;

    /**
     * 最近一次同步时间，从未同步时为空
     */
    @Schema(description = "最近一次同步时间，从未同步时为空")
    private LocalDateTime syncedAt;

    /**
     * 缓存是否已过期
     */
    @Schema(description = "缓存是否已过期",
            example = "false")
    private boolean stale;

}
