package com.dwl.ai.client.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI 服务健康状态
 * <p>
 * 与 AI 服务 app/models/health.py 的 HealthResult 对齐
 *
 * @Author ByDWL
 */
@Data
@Schema(description = """
        AI 服务健康状态
        
        与 AI 服务 app/models/health.py 的 HealthResult 对齐
        """)
public class AiHealthResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 服务状态
     */
    @Schema(description = "服务状态")
    private String status;

    /**
     * 服务版本
     */
    @Schema(description = "服务版本")
    private String version;

    /**
     * LLM 模式，如 llm / mock
     */
    @Schema(description = "LLM 模式，如 llm / mock")
    private String llmMode;
}
