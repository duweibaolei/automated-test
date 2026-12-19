package com.dwl.service.system.application.query.role;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 角色详情查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "角色详情查询")
public class RoleDetailQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 角色 ID
     */
    @NotNull(message = "角色 ID 不能为空")
    @Schema(description = "角色 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long roleId;
}
