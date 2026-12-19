package com.dwl.service.test_management.application.vo.testcase.generation;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI 用例生成结果视图
 *
 * @Author ByDWL
 */
@Data
@Schema(description = "AI 用例生成结果视图")
public class TestCaseGenerationVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否预览结果
     */
    @Schema(description = "是否预览结果",
            example = "true")
    private boolean preview;

    /**
     * AI 结果来源 llm/heuristic
     */
    @Schema(description = "AI 结果来源 llm/heuristic",
            example = "llm")
    private String source;

    /**
     * LLM 调用状态
     */
    @Schema(description = "LLM 调用状态",
            example = "ok")
    private String llmStatus;

    /**
     * 预览草稿或已落库用例
     */
    @Schema(description = "预览草稿或已落库用例")
    private List<GeneratedTestCaseVO> testCases;

    /**
     * 因同名被跳过的用例名称
     */
    @Schema(description = "因同名被跳过的用例名称")
    private List<String> skipped;

    /**
     * 命中人工维护用例、建议更新的用例名称
     */
    @Schema(description = "命中人工维护用例、建议更新的用例名称")
    private List<String> suggestions;
}
