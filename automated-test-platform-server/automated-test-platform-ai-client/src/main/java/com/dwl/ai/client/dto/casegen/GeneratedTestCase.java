package com.dwl.ai.client.dto.casegen;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 生成的测试用例
 * <p>
 * 对齐 AI 服务 app/models/case_generation/test_case.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        生成的测试用例
        
        对齐 AI 服务 app/models/case_generation/test_case.py
        """)
public class GeneratedTestCase {

    /**
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String name;

    /**
     * 测试步骤
     */
    @Schema(description = "测试步骤")
    private List<TestStep> steps;

    /**
     * 断言列表
     */
    @Schema(description = "断言列表")
    private List<String> assertions;
}
