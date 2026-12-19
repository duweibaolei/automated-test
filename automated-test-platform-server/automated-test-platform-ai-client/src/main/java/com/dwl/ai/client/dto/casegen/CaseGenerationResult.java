package com.dwl.ai.client.dto.casegen;

import com.dwl.common.enums.ai.client.AiLlmStatus;
import com.dwl.common.enums.ai.client.AiResultSource;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 用例生成结果
 * <p>
 * 对齐 AI 服务 app/models/case_generation/result.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        用例生成结果
        
        对齐 AI 服务 app/models/case_generation/result.py
        """)
public class CaseGenerationResult {

    /**
     * 结果来源
     */
    @Schema(description = "结果来源")
    private AiResultSource source;

    /**
     * LLM 调用状态
     */
    @Schema(description = "LLM 调用状态")
    private AiLlmStatus llmStatus;

    /**
     * 页面 URL
     */
    @Schema(description = "页面 URL")
    private String pageUrl;

    /**
     * 生成的用例列表
     */
    @Schema(description = "生成的用例列表")
    private List<GeneratedTestCase> testCases;
}
