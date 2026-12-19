package com.dwl.ai.client.dto.summary;

import com.dwl.common.enums.ai.client.AiLlmStatus;
import com.dwl.common.enums.ai.client.AiResultSource;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 变更摘要结果
 * <p>
 * 对齐 AI 服务 app/models/summary/result.py
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        变更摘要结果
        
        对齐 AI 服务 app/models/summary/result.py
        """)
public class ChangeSummaryResult {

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
     * 变更摘要
     */
    @Schema(description = "变更摘要")
    private String summary;

    /**
     * 测试建议列表
     */
    @Schema(description = "测试建议列表")
    private List<String> testSuggestions;

    /**
     * 变更文件列表
     */
    @Schema(description = "变更文件列表")
    private List<String> changedFiles;
}
