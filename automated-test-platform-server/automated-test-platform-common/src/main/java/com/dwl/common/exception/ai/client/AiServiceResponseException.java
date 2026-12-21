package com.dwl.common.exception.ai.client;

import com.dwl.common.enums.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;

/**
 * AI 服务返回体异常
 * <p>
 * 返回体无法解析、业务码非 200、data 为空或请求被拒绝（4xx）时抛出，错误码 5004，
 * 这类失败不重试，因为重试不会改变契约或参数问题。
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 服务返回体异常
        
        返回体无法解析、业务码非 200、data 为空或请求被拒绝（4xx）时抛出，错误码 5004
        这类失败不重试，因为重试不会改变契约或参数问题
        """)
public class AiServiceResponseException extends AiServiceException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 使用消息构造异常
     *
     * @param message 错误消息
     */
    public AiServiceResponseException(String message) {
        super(ErrorCode.AI_SERVICE_RESPONSE_INVALID, message);
    }

    /**
     * 使用消息与原因构造异常
     *
     * @param message 错误消息
     * @param cause   原因异常
     */
    public AiServiceResponseException(String message, Throwable cause) {
        super(ErrorCode.AI_SERVICE_RESPONSE_INVALID, message, cause);
    }
}