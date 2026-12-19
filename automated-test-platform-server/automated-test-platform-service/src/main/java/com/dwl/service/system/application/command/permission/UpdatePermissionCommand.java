package com.dwl.service.system.application.command.permission;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.Permission;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;

import static com.dwl.common.constant.common.DaoConstant.*;

/**
 * 更新权限命令
 * <p>
 * 部分更新语义：除权限 ID 外均为可选，为空则不更新
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = Permission.class, includeSuperclass = true,
        exclude = {"children", FIELD_ID, FIELD_CREATED_AT, FIELD_UPDATED_AT, FIELD_IS_DELETE})
@Schema(description = """
        更新权限命令
        
        部分更新语义：除权限 ID 外均为可选，为空则不更新
        """)
public class UpdatePermissionCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 权限 ID
     */
    @NotNull(message = "权限 ID 不能为空")
    @Schema(description = "权限 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long permissionId;
}
