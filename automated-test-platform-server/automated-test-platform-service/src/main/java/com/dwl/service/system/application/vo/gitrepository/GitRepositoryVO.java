package com.dwl.service.system.application.vo.gitrepository;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.util.BeanCopyUtils;
import com.dwl.common.vo.StatusVO;
import com.dwl.model.domain.system.aggregate.GitRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * Git 仓库配置视图对象
 * <p>
 * 不包含敏感字段。
 *
 * @Author ByDWL
 */
@Data
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = GitRepository.class, includeSuperclass = false,
        exclude = {"credentialKey", "webhookSecret"})
@Schema(description = """
        Git 仓库配置视图对象
        
        不包含敏感字段。
        """)
public class GitRepositoryVO extends StatusVO {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Git 仓库聚合根转 VO
     *
     * @param gitRepository Git 仓库聚合根
     * @return Git 仓库 VO
     */
    public static GitRepositoryVO from(GitRepository gitRepository) {
        return BeanCopyUtils.copy(gitRepository, GitRepositoryVO.class);
    }
}
