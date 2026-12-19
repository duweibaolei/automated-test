package com.dwl.ai.client.dto.casegen;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 测试步骤
 * <p>
 * 对齐 AI 服务 app/models/case_generation/test_step.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        测试步骤
        
        对齐 AI 服务 app/models/case_generation/test_step.py
        """)
public class TestStep {

    /**
     * 动作
     */
    @Schema(description = "动作")
    private String action;

    /**
     * 目标
     */
    @Schema(description = "目标")
    private String target;

    /**
     * 输入值
     */
    @Schema(description = "输入值")
    private String value = "";
}
