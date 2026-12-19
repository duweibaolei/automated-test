package com.dwl.service.test_management.application.vo.testcase.generation;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI 生成用例步骤视图
 *
 * @Author ByDWL
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI 生成用例步骤视图")
public class GeneratedStepVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 动作
     */
    @Schema(description = "动作")
    private String action;

    /**
     * 动作目标
     */
    @Schema(description = "动作目标")
    private String target;

    /**
     * 动作值
     */
    @Schema(description = "动作值")
    private String value;
}
