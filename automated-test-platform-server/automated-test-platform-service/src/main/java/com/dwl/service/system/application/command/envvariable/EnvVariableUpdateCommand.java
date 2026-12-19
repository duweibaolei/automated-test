package com.dwl.service.system.application.command.envvariable;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.EnvVariable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 更新环境变量命令
 * <p>
 * 部分更新语义：变量值为空或为掩码 ****** 时不修改，描述与敏感标识为空时不修改
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = EnvVariable.class, includeSuperclass = false)
@Schema(description = """
        更新环境变量命令
        
        部分更新语义：变量值为空或为掩码 ****** 时不修改，描述与敏感标识为空时不修改
        """)
public class EnvVariableUpdateCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 变量 ID
     */
    @NotNull(message = "变量 ID 不能为空")
    @Schema(description = "变量 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;
}
