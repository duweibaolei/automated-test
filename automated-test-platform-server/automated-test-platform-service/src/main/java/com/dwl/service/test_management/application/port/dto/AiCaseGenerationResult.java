package com.dwl.service.test_management.application.port.dto;

import com.dwl.common.enums.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * AI 用例生成结果
 * <p>
 * 同时承载成功草稿与失败原因，调用方不依赖异常控制流程
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        AI 用例生成结果
        
        同时承载成功草稿与失败原因，调用方不依赖异常控制流程
        """)
public class AiCaseGenerationResult {

    /**
     * 是否拿到可用草稿
     *
     */
    private boolean generated;

    /**
     * 结果来源 llm/heuristic
     *
     */
    private String source;

    /**
     * LLM 状态
     *
     */
    private String llmStatus;

    /**
     * 生成的用例草稿
     *
     */
    private List<AiGeneratedCaseDraft> testCases;

    /**
     * 失败错误码
     *
     */
    private ErrorCode failureCode;

    /**
     * 失败原因
     *
     */
    private String failureReason;
}
