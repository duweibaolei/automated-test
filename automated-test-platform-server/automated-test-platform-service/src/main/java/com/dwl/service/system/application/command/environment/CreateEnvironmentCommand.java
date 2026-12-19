package com.dwl.service.system.application.command.environment;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.Environment;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 创建环境命令
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = Environment.class, includeSuperclass = false)
@Schema(description = "创建环境命令")
public class CreateEnvironmentCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;
}
