package com.dwl.service.system.application.command.environment;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.Environment;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.*;

/**
 * 更新环境命令
 * <p>
 * 部分更新语义：环境编码/名称/基础 URL/描述/状态均可选，为空则不更新
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = Environment.class, includeSuperclass = true,
        exclude = {FIELD_ID, FIELD_CREATED_AT, FIELD_UPDATED_AT, FIELD_IS_DELETE})
@Schema(description = """
        更新环境命令
        
        部分更新语义：环境编码/名称/基础 URL/描述/状态均可选，为空则不更新
        """)
public class UpdateEnvironmentCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 环境 ID
     */
    @NotNull(message = "环境 ID 不能为空")
    @Schema(description = "环境 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long envId;
}
