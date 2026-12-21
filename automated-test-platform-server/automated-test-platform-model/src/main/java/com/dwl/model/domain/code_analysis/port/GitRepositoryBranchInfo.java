package com.dwl.model.domain.code_analysis.port;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 仓库分支缓存快照
 * <p>
 * 代码分析域从系统管理域获取的分支缓存快照，只包含分支名与同步时间，
 * 避免分析域依赖系统管理域的分支聚合根与表结构
 *
 * @param branchNames 分支名列表（默认分支置首）
 * @param syncedAt    最近同步时间
 * @Author ByDWL
 */
@Schema(description = """
        仓库分支缓存快照
        
        代码分析域从系统管理域获取的分支缓存快照，只包含分支名与同步时间，
        避免分析域依赖系统管理域的分支聚合根与表结构
        """)
public record GitRepositoryBranchInfo(
        @Schema(description = "分支名列表") List<String> branchNames,
        @Schema(description = "最近同步时间") LocalDateTime syncedAt
) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
}