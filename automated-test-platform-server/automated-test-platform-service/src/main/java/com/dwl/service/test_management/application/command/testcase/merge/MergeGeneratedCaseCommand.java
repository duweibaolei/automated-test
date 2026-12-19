package com.dwl.service.test_management.application.command.testcase.merge;

import com.dwl.common.enums.testmanagement.CasePriority;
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
 * 合并 AI 建议用例命令
 * <p>
 * 把人工确认后的合并结果落到已有用例：基础信息取命令中的值，步骤整体替换为合并后的步骤，
 * 来源由服务端置为 hybrid
 *
 * @Author ByDWL
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = """
        合并 AI 建议用例命令
        
        把人工确认后的合并结果落到已有用例：基础信息取命令中的值，步骤整体替换为合并后的步骤，
        来源由服务端置为 hybrid
        """)
public class MergeGeneratedCaseCommand implements Serializable {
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
     * 合并前读取到的用例版本号，用于乐观锁前置校验
     */
    @Schema(description = "合并前读取到的用例版本号，用于乐观锁前置校验",
            example = "3")
    private Integer expectedVersion;

    /**
     * 用例名称 (为空则不修改)
     */
    @Size(max = 256, message = "用例名称长度不能超过 256")
    @Schema(description = "用例名称 (为空则不修改)",
            example = "用户登录 - 正常流程")
    private String caseName;

    /**
     * 用例描述 (为空则不修改)
     */
    @Schema(description = "用例描述 (为空则不修改)")
    private String description;

    /**
     * 前置条件 (为空则不修改)
     */
    @Schema(description = "前置条件 (为空则不修改)")
    private String preCondition;

    /**
     * 优先级：P0/P1/P2 (为空则不修改)
     */
    @Schema(description = "优先级：P0/P1/P2 (为空则不修改)",
            example = "P1",
            implementation = CasePriority.class)
    private String priority;

    /**
     * 合并后的完整步骤列表，服务端按列表顺序重新编号
     */
    @Valid
    @Size(max = 100, message = "合并后的步骤不能超过 100 条")
    @Schema(description = "合并后的完整步骤列表，服务端按列表顺序重新编号")
    private List<MergeCaseStepCommand> steps;
}
