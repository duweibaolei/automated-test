package com.dwl.service.system.application.command.permission;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.Permission;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

/**
 * 创建权限命令
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = Permission.class, includeSuperclass = false, exclude = "children")
@Schema(description = "创建权限命令")
public class CreatePermissionCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;
}
