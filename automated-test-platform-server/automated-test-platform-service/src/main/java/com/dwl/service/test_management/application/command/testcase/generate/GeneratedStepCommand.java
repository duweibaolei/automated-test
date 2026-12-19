package com.dwl.service.test_management.application.command.testcase.generate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 待落库的 AI 用例步骤
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "待落库的 AI 用例步骤")
public class GeneratedStepCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 动作，如 navigate/verify/click
     */
    @NotBlank(message = "步骤动作不能为空")
    @Size(max = 64, message = "步骤动作长度不能超过 64")
    @Schema(description = "动作，如 navigate/verify/click",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String action;

    /**
     * 动作目标
     */
    @Size(max = 512, message = "步骤目标长度不能超过 512")
    @Schema(description = "动作目标")
    private String target;

    /**
     * 动作值
     */
    @Size(max = 512, message = "步骤值长度不能超过 512")
    @Schema(description = "动作值")
    private String value;
}
