package com.dwl.service.code_analysis.application.vo.git;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.code_analysis.aggregate.GitCommit;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * Git 提交记录视图对象
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = GitCommit.class, includeSuperclass = false)
@Schema(description = "Git 提交记录视图对象")
public class GitCommitVO extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 提交记录 ID
     */
    @Schema(description = "提交记录 ID",
            example = "1")
    private Long id;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
