package com.dwl.ai.client.dto.rootcause;

import com.dwl.common.enums.ai.client.AiLlmStatus;
import com.dwl.common.enums.ai.client.AiResultSource;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 根因分析结果
 * <p>
 * 对齐 AI 服务 app/models/root_cause/result.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        根因分析结果
        
        对齐 AI 服务 app/models/root_cause/result.py
        """)
public class RootCauseResult {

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
     * 用例名称
     */
    @Schema(description = "用例名称")
    private String caseName;

    /**
     * 可能根因
     */
    @Schema(description = "可能根因")
    private String rootCause;

    /**
     * 置信度 (0-1)
     */
    @Schema(description = "置信度 (0-1)")
    private double confidence;

    /**
     * 修复建议列表
     */
    @Schema(description = "修复建议列表")
    private List<String> suggestions;

    /**
     * 原始错误信息
     */
    @Schema(description = "原始错误信息")
    private String errorMessage;
}
