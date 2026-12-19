package com.dwl.service.system.application.command.role;

import com.dwl.common.dynamic.DynamicFieldSource;
import com.dwl.common.dynamic.DynamicFieldSupport;
import com.dwl.model.domain.system.aggregate.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.List;

import static com.dwl.common.constant.common.DaoConstant.*;

/**
 * 更新角色命令
 * <p>
 * 部分更新语义：仅更新非空字段 (名称/描述/状态);
 * permissionIds 非 null 时整体覆盖权限 (含空列表 = 清空)
 *
 * @Author ByDWL
 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@DynamicFieldSource(value = Role.class, includeSuperclass = true,
        exclude = {"roleCode", "permissions", FIELD_ID, FIELD_CREATED_AT, FIELD_UPDATED_AT, FIELD_IS_DELETE})
@Schema(description = """
        更新角色命令
        
        部分更新语义：仅更新非空字段 (名称/描述/状态);
        permissionIds 非 null 时整体覆盖权限 (含空列表 = 清空)
        """)
public class UpdateRoleCommand extends DynamicFieldSupport {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 角色 ID
     */
    @NotNull(message = "角色 ID 不能为空")
    @Schema(description = "角色 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long roleId;

    /**
     * 权限 ID 列表 (非 null 时整体覆盖，空列表 = 清空权限)
     */
    @Schema(description = "权限 ID 列表 (非 null 时整体覆盖，空列表 = 清空权限)")
    private List<Long> permissionIds;
}
