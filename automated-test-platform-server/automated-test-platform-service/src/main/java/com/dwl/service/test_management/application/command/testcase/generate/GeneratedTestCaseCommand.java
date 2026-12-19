package com.dwl.service.test_management.application.command.testcase.generate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 待落库的 AI 用例草稿
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "待落库的 AI 用例草稿")
public class GeneratedTestCaseCommand implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用例名称
     */
    @NotBlank(message = "用例名称不能为空")
    @Size(max = 256, message = "用例名称长度不能超过 256")
    @Schema(description = "用例名称",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /**
     * 测试步骤
     */
    @Valid
    @Size(max = 50, message = "步骤不能超过 50 条")
    @Schema(description = "测试步骤")
    private List<GeneratedStepCommand> steps;

    /**
     * 断言列表
     */
    @Size(max = 20, message = "断言不能超过 20 条")
    @Schema(description = "断言列表")
    private List<String> assertions;
}
