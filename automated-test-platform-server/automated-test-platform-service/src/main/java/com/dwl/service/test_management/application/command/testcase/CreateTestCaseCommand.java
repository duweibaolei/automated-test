package com.dwl.service.test_management.application.command.testcase;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.testmanagement.CasePriority;
import com.dwl.service.test_management.application.dto.CaseScopeDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 创建测试用例命令
 * <p>
 * 用例编号由后端生成，命令中不包含 caseNo
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        创建测试用例命令
        
        用例编号由后端生成，命令中不包含 caseNo
        """)
public class CreateTestCaseCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例名称
     */
    @NotBlank(message = "用例名称不能为空")
    @Size(max = 256, message = "用例名称长度不能超过 256")
    @Schema(description = "用例名称",
            example = "用户登录 - 正常流程",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String caseName;

    /**
     * 所属模块
     */
    @Size(max = 64, message = "所属模块长度不能超过 64")
    @Schema(description = "所属模块",
            example = "用户管理")
    private String moduleName;

    /**
     * 来源：auto/manual/hybrid (默认 manual)
     */
    @Schema(description = "来源：auto/manual/hybrid (默认 manual)",
            example = "manual",
            implementation = SourceType.class)
    private String source;

    /**
     * 优先级：P0/P1/P2 (默认 P2)
     */
    @Schema(description = "优先级：P0/P1/P2 (默认 P2)",
            example = "P2",
            implementation = CasePriority.class)
    private String priority;

    /**
     * 用例描述
     */
    @Schema(description = "用例描述",
            example = "验证用户名密码登录的完整流程")
    private String description;

    /**
     * 前置条件
     */
    @Schema(description = "前置条件",
            example = "已存在可登录的测试账号")
    private String preCondition;

    /**
     * 执行环境 ID
     */
    @Schema(description = "执行环境 ID",
            example = "1")
    private Long envId;

    /**
     * 覆盖范围列表 (可选)
     */
    @Valid
    @Schema(description = "覆盖范围列表 (可选)")
    private List<CaseScopeDTO> scopes;
}
