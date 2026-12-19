package com.dwl.service.system.application.command.gitrepository;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.GitRepository;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.*;

/**
 * 更新 Git 仓库配置命令
 * <p>
 * 部分更新语义：仅更新非空字段
 * 认证密钥为空时保留原密钥，不覆盖
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = GitRepository.class, includeSuperclass = true,
        exclude = {FIELD_ID, FIELD_CREATED_AT, FIELD_UPDATED_AT, FIELD_IS_DELETE})
@Schema(description = """
        更新 Git 仓库配置命令
        
        部分更新语义：仅更新非空字段
        认证密钥为空时保留原密钥，不覆盖
        """)
public class UpdateGitRepositoryCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 仓库 ID
     */
    @Schema(description = "仓库 ID", example = "1")
    private Long repoId;
}
