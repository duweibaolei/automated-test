package com.dwl.service.test_management.application.port.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

/**
 * AI 用例生成请求
 * <p>
 * 应用层到 AI 端口的入参，与 AI 服务 CaseGenerationRequest 语义一致
 *
 * @Author ByDWL
 */
@Data
@Builder
@Schema(description = """
        AI 用例生成请求
        
        应用层到 AI 端口的入参，与 AI 服务 CaseGenerationRequest 语义一致
        """)
public class AiCaseGenerationRequest {

    /**
     * 页面 URL
     */
    private String pageUrl;

    /**
     * 页面描述
     *
     */
    private String pageDescription;

    /**
     * 需求描述
     *
     */
    private String requirement;
}
