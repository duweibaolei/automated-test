package com.dwl.service.system.application.query.permission;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 权限树查询
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "权限树查询")
public class PermissionTreeQuery implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 权限名称 (模糊查询)
     */
    @Schema(description = "权限名称 (模糊查询)", example = "用户")
    private String permissionName;

    /**
     * 状态筛选：1-启用 0-禁用 null-全部
     */
    @Schema(description = "状态筛选：1-启用 0-禁用 null-全部", example = "1")
    private Integer status;
}
