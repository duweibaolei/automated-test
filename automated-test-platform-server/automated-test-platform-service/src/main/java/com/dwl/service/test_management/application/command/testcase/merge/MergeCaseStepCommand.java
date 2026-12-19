package com.dwl.service.test_management.application.command.testcase.merge;

import com.dwl.common.enums.execution.ActionType;
import com.dwl.common.enums.execution.AssertType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

import static com.dwl.common.constant.testmanagement.TestManagementConstant.STEP_ACTION_TYPE_REQUIRED_MESSAGE;

/**
 * 合并 AI 建议时的用例步骤入参
 * <p>
 * 只承载合并后步骤的字段值，顺序由列表下标决定，服务端统一从 1 重新编号
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        合并 AI 建议时的用例步骤入参
        
        只承载合并后步骤的字段值，顺序由列表下标决定，服务端统一从 1 重新编号
        """)
public class MergeCaseStepCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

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
}
