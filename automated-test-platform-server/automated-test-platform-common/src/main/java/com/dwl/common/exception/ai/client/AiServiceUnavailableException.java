package com.dwl.common.exception.ai.client;

import com.dwl.common.enums.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;

/**
 * AI 服务不可用异常
 * <p>
 * 连接失败、HTTP 5xx 或调用被禁用时抛出，错误码 5002
 *
 * @Author ByDWL
 */
@Schema(description = """
        AI 服务不可用异常
        
        连接失败、HTTP 5xx 或调用被禁用时抛出，错误码 5002
        """)
public class AiServiceUnavailableException extends AiServiceException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 使用消息构造异常
     *
     * @param message 错误消息
     */
    public AiServiceUnavailableException(String message) {
        super(ErrorCode.AI_SERVICE_UNAVAILABLE, message);
    }

    /**
     * 使用消息与原因构造异常
     *
     * @param message 错误消息
     * @param cause   原因异常
     */
    public AiServiceUnavailableException(String message, Throwable cause) {
        super(ErrorCode.AI_SERVICE_UNAVAILABLE, message, cause);
    }
}