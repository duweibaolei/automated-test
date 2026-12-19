package com.dwl.common.enums.ai.client;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 服务 LLM 调用状态
 * <p>
 * 对齐 AI 服务 app/models/enums/llm_status.py 的 7 种取值
 *
 * @Author ByDWL
 */
@Getter
@AllArgsConstructor
@Schema(description = """
        AI 服务 LLM 调用状态
        
        对齐 AI 服务 app/models/enums/llm_status.py 的 7 种取值
        """)
public enum AiLlmStatus {

    /**
     * 模型调用成功
     */
    OK("ok", "模型调用成功"),

    /**
     * 未启用模型
     */
    DISABLED("disabled", "未启用模型"),

    /**
     * 调用超时
     */
    TIMEOUT("timeout", "调用超时"),

    /**
     * HTTP 错误
     */
    HTTP_ERROR("http_error", "HTTP 错误"),

    /**
     * 业务码失败
     */
    BUSINESS_ERROR("business_error", "业务码失败"),

    /**
     * 响应结构不符合预期
     */
    INVALID_RESPONSE("invalid_response", "响应结构不符合预期"),

    /**
     * 模型输出无法解析
     */
    INVALID_OUTPUT("invalid_output", "模型输出无法解析");

    /**
     * AI 契约编码
     */
    private final String code;

    /**
     * 中文描述
     */
    private final String description;

    /**
     * 按 AI 契约编码解析
     *
     * @param code 契约编码
     * @return LLM 调用状态
     */
    @JsonCreator
    public static AiLlmStatus of(String code) {
        for (AiLlmStatus value : values()) {
            if (value.code.equalsIgnoreCase(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("未知 AI LLM 状态：" + code);
    }

    /**
     * 输出 AI 契约编码
     *
     * @return 编码
     */
    @JsonValue
    public String getCode() {
        return code;
    }
}
