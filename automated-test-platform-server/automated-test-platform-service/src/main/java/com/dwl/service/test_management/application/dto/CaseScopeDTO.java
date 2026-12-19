package com.dwl.service.test_management.application.dto;

import com.dwl.common.enums.testmanagement.ScopeType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用例覆盖范围入参
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "用例覆盖范围入参")
public class CaseScopeDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 范围类型
     */
    @NotBlank(message = "覆盖范围类型不能为空")
    @Schema(description = "范围类型",
            example = "backend_service",
            requiredMode = Schema.RequiredMode.REQUIRED,
            implementation = ScopeType.class)
    private String scopeType;

    /**
     * 范围路径模式：精确值或以 * 结尾的前缀
     */
    @NotBlank(message = "覆盖范围路径不能为空")
    @Size(max = 512, message = "覆盖范围路径长度不能超过 512")
    @Schema(description = "范围路径模式：精确值或以 * 结尾的前缀",
            example = "src/service/*",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String scopePathPattern;
}
