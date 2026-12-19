package com.dwl.service.system.application.command.permission;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 删除权限命令
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "删除权限命令")
public class DeletePermissionCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 权限 ID
     */
    @NotNull(message = "权限 ID 不能为空")
    @Schema(description = "权限 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long permissionId;
}
