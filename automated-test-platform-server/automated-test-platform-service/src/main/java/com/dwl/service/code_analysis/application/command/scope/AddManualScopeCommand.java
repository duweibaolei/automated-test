package com.dwl.service.code_analysis.application.command.scope;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 人工新增影响范围命令
 * <p>
 * 在自动分析结论之外补充一条人工范围，分析 ID 以接口路径为准
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        人工新增影响范围命令
        
        在自动分析结论之外补充一条人工范围，分析 ID 以接口路径为准
        """)
public class AddManualScopeCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 分析 ID
     */
    @Schema(description = "分析 ID",
            example = "1")
    private Long analysisId;

    /**
     * 范围类型
     */
    @NotBlank(message = "范围类型不能为空")
    @Pattern(regexp = "frontend_page|frontend_component|backend_api|backend_service|database_table",
            message = "范围类型只能为 frontend_page/frontend_component/backend_api/backend_service/database_table")
    @Schema(description = "范围类型",
            example = "backend_api",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String scopeType;

    /**
     * 范围名称
     */
    @NotBlank(message = "范围名称不能为空")
    @Size(max = 256, message = "范围名称不能超过 256 字符")
    @Schema(description = "范围名称",
            example = "登录接口",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String scopeName;

    /**
     * 范围路径/标识
     */
    @NotBlank(message = "范围路径不能为空")
    @Size(max = 512, message = "范围路径不能超过 512 字符")
    @Schema(description = "范围路径/标识",
            example = "/api/auth/login",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String scopePath;

    /**
     * 新增原因
     */
    @Size(max = 500, message = "新增原因不能超过 500 字符")
    @Schema(description = "新增原因",
            example = "核心认证链路，自动规则未覆盖")
    private String reason;
}
