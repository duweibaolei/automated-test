package com.dwl.service.system.application.vo.gitrepository;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.model.domain.system.aggregate.RepositoryBranch;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;

/**
 * 仓库分支视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = RepositoryBranch.class, includeSuperclass = false,
        exclude = {"repositoryId", "isDefault", "syncedAt"})
@Schema(description = "仓库分支视图对象")
public class RepositoryBranchVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否默认分支
     */
    @Schema(description = "是否默认分支",
            example = "false")
    private Boolean defaultBranch;

    /**
     * 仓库分支聚合根转 VO
     *
     * @param branch 仓库分支聚合根
     * @return 仓库分支 VO
     */
    public static RepositoryBranchVO from(RepositoryBranch branch) {
        return BeanCopyUtils.copy(branch, RepositoryBranchVO.class, (source, target) ->
                target.setDefaultBranch(Integer.valueOf(1).equals(source.getIsDefault())));
    }
}
