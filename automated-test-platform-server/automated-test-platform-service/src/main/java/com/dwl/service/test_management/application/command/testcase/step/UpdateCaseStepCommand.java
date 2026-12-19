package com.dwl.service.test_management.application.command.testcase.step;

import com.dwl.common.enums.execution.ActionType;
import com.dwl.common.enums.execution.AssertType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.STEP_ACTION_TYPE_REQUIRED_MESSAGE;

/**
 * 更新用例步骤命令
 * <p>
 * 只更新步骤字段，不改变步骤顺序；调整顺序请使用步骤排序接口
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        更新用例步骤命令
        
        只更新步骤字段，不改变步骤顺序；调整顺序请使用步骤排序接口
        """)
public class UpdateCaseStepCommand implements Serializable {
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
     * 步骤 ID
     */
    @Schema(description = "步骤 ID",
            example = "1")
    @NotNull(message = "步骤 ID 不能为空")
    private Long stepId;

    /**
     * 操作元素 ID
     */
    @Schema(description = "操作元素 ID")
    private Long elementId;

    /**
     * 动作类型
     */
    @NotBlank(message = STEP_ACTION_TYPE_REQUIRED_MESSAGE)
    @Size(max = 32, message = "步骤动作类型长度不能超过 32")
    @Schema(description = "动作类型",
            example = "click",
            implementation = ActionType.class,
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String actionType;

    /**
     * 输入值 (动作参数)
     */
    @Size(max = 512, message = "输入值长度不能超过 512")
    @Schema(description = "输入值 (动作参数)")
    private String actionValue;

    /**
     * 断言类型
     */
    @Size(max = 32, message = "断言类型长度不能超过 32")
    @Schema(description = "断言类型",
            example = "text_match",
            implementation = AssertType.class)
    private String assertType;

    /**
     * 断言期望值
     */
    @Size(max = 512, message = "断言期望值长度不能超过 512")
    @Schema(description = "断言期望值")
    private String assertValue;

    /**
     * 等待超时 (毫秒)
     */
    @Schema(description = "等待超时 (毫秒)",
            example = "5000")
    private Integer waitTimeout;

    /**
     * 步骤描述
     */
    @Size(max = 256, message = "步骤描述长度不能超过 256")
    @Schema(description = "步骤描述")
    private String description;
}
