package com.dwl.service.code_analysis.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * AI 变更摘要结果
 * <p>
 * 同时承载成功结果与降级原因，避免调用方依赖异常控制流程
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        AI 变更摘要结果
        
        同时承载成功结果与降级原因，避免调用方依赖异常控制流程
        """)
public class AiChangeSummaryResult {

    /**
     * 是否拿到可用摘要
     */
    private boolean generated;

    /**
     * 变更摘要
     */
    private String summary;

    /**
     * 测试建议列表
     */
    private List<String> testSuggestions;

    /**
     * AI 服务返回的结果来源
     */
    private String source;

    /**
     * 不可用原因，generated=false 时有值
     */
    private String failureReason;
}
