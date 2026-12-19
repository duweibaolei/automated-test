package com.dwl.service.test_management.application.command.testcase;

import com.dwl.common.enums.SourceType;
import com.dwl.common.enums.testmanagement.CasePriority;
import com.dwl.service.test_management.application.dto.CaseScopeDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 更新测试用例命令
 * <p>
 * 部分更新语义：字段为 null 表示不修改；scopes 为 null 表示不改动覆盖范围，
 * 传空数组表示清空覆盖范围
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        更新测试用例命令
        
        部分更新语义：字段为 null 表示不修改；scopes 为 null 表示不改动覆盖范围，
        传空数组表示清空覆盖范围
        """)
public class UpdateTestCaseCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例 ID
     */
    @Schema(description = "用例 ID",
            example = "1")
    @NotNull(message = "用例 ID 不能为空")
    private Long caseId;

    /**
     * 用例名称 (为空则不更新)
     */
    @Size(max = 256, message = "用例名称长度不能超过 256")
    @Schema(description = "用例名称 (为空则不更新)",
            example = "用户登录 - 正常流程")
    private String caseName;

    /**
     * 所属模块 (为空则不更新)
     */
    @Size(max = 64, message = "所属模块长度不能超过 64")
    @Schema(description = "所属模块 (为空则不更新)",
            example = "用户管理")
    private String moduleName;

    /**
     * 来源：auto/manual/hybrid (为空则不更新)
     */
    @Schema(description = "来源：auto/manual/hybrid (为空则不更新)",
            example = "manual",
            implementation = SourceType.class)
    private String source;

    /**
     * 优先级：P0/P1/P2 (为空则不更新)
     */
    @Schema(description = "优先级：P0/P1/P2 (为空则不更新)",
            example = "P1",
            implementation = CasePriority.class)
    private String priority;

    /**
     * 状态：active/unstable/disabled/draft (为空则不更新)
     */
    @Schema(description = "状态：active/unstable/disabled/draft (为空则不更新)",
            example = "active")
    private String status;

    /**
     * 用例描述 (为空则不更新)
     */
    @Schema(description = "用例描述 (为空则不更新)")
    private String description;

    /**
     * 前置条件 (为空则不更新)
     */
    @Schema(description = "前置条件 (为空则不更新)")
    private String preCondition;

    /**
     * 执行环境 ID (为空则不更新)
     */
    @Schema(description = "执行环境 ID (为空则不更新)")
    private Long envId;

    /**
     * 覆盖范围列表 (null 表示不改动，空数组表示清空)
     */
    @Valid
    @Schema(description = "覆盖范围列表 (null 表示不改动，空数组表示清空)")
    private List<CaseScopeDTO> scopes;
}
